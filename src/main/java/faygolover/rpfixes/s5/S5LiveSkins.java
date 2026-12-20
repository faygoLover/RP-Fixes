package faygolover.rpfixes.s5;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.brigadier.arguments.StringArgumentType;
import faygolover.rpfixes.FixesConfig;
import faygolover.rpfixes.FixesNet;
import faygolover.rpfixes.RpFixes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Живая смена скинов S5 прямо во время сессии без перезахода на сервер.
 * Панель s5panel после сохранения/переключения скина вызывает по RCON:
 *   /s5skin reload <uuid> <sha256> <classic|slim>
 * Сервер запоминает переопределение на текущую сессию и рассылает пакет всем игрокам;
 * клиенты асинхронно скачивают PNG с https://departmentmc.ru/auth/textures/<sha256>.png
 * и на лету регистрируют DynamicTexture, подменяемую через AbstractClientPlayerSkinMixin.
 */
public final class S5LiveSkins {
    private S5LiveSkins() {}

    private static final Pattern SHA256_RE = Pattern.compile("^[0-9a-f]{64}$");
    private static final Map<UUID, SkinEntry> ACTIVE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> REFRESH_COOLDOWN = new ConcurrentHashMap<>();

    public record SkinEntry(String url, String sha256, String model) {}

    public static void onRegisterCommands(RegisterCommandsEvent e) {
        // Пользовательская команда /skin refresh (доступна всем игрокам с кулдауном 5 сек)
        e.getDispatcher().register(
                Commands.literal("skin")
                        .then(Commands.literal("refresh")
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayer();
                                    if (sp != null) {
                                        long now = System.currentTimeMillis();
                                        Long prev = REFRESH_COOLDOWN.get(sp.getUUID());
                                        if (prev != null && now - prev < 5000L) {
                                            ctx.getSource().sendFailure(Component.literal("Подождите пару секунд перед повторным обновлением скинов."));
                                            return 0;
                                        }
                                        REFRESH_COOLDOWN.put(sp.getUUID(), now);
                                    }
                                    refreshAllOnline(ctx.getSource().getServer(), sp);
                                    return 1;
                                }))
        );

        e.getDispatcher().register(
                Commands.literal("s5skin")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("reload")
                                .then(Commands.argument("uuid", StringArgumentType.word())
                                        .then(Commands.argument("sha256", StringArgumentType.word())
                                                .then(Commands.argument("model", StringArgumentType.word())
                                                        .executes(ctx -> {
                                                            String rawUuid = StringArgumentType.getString(ctx, "uuid");
                                                            String sha = StringArgumentType.getString(ctx, "sha256").toLowerCase();
                                                            String model = StringArgumentType.getString(ctx, "model").toLowerCase();
                                                            UUID uuid;
                                                            try {
                                                                uuid = UUID.fromString(rawUuid);
                                                            } catch (IllegalArgumentException ex) {
                                                                ctx.getSource().sendFailure(Component.literal("Некорректный UUID: " + rawUuid));
                                                                return 0;
                                                            }
                                                            if (!SHA256_RE.matcher(sha).matches()) {
                                                                ctx.getSource().sendFailure(Component.literal("Некорректный sha256"));
                                                                return 0;
                                                            }
                                                            String normModel = "slim".equals(model) ? "slim" : "default";
                                                            String base = FixesConfig.S5_SKIN_BASE_URL.get();
                                                            if (base == null || base.isBlank()) {
                                                                ctx.getSource().sendFailure(Component.literal("s5_skin_base_url не задан в конфиге"));
                                                                return 0;
                                                            }
                                                            String url = (base.endsWith("/") ? base : base + "/") + sha + ".png";
                                                            SkinEntry entry = new SkinEntry(url, sha, normModel);
                                                            ACTIVE.put(uuid, entry);
                                                            broadcast(ctx.getSource().getServer(), uuid, entry);
                                                            ctx.getSource().sendSuccess(() -> Component.literal("S5Skin обновлён: " + uuid), false);
                                                            return 1;
                                                        })))))
                        .then(Commands.literal("clear")
                                .then(Commands.argument("uuid", StringArgumentType.word())
                                        .executes(ctx -> {
                                            UUID uuid;
                                            try {
                                                uuid = UUID.fromString(StringArgumentType.getString(ctx, "uuid"));
                                            } catch (IllegalArgumentException ex) {
                                                ctx.getSource().sendFailure(Component.literal("Некорректный UUID"));
                                                return 0;
                                            }
                                            ACTIVE.remove(uuid);
                                            broadcast(ctx.getSource().getServer(), uuid, new SkinEntry("", "", ""));
                                            return 1;
                                        })))
        );
    }

    /**
     * Вход: новичку — скины тех, кто сейчас онлайн (а не всех, кто заходил с запуска сервера); остальным — скин новичка,
     * если он у них ещё не стоит (их не было онлайн, когда скин сменился). Записи ушедших остаются на сессию сервера.
     */
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp) || sp.getServer() == null) return;
        for (ServerPlayer other : sp.getServer().getPlayerList().getPlayers()) {
            SkinEntry v = ACTIVE.get(other.getUUID());
            if (v != null) FixesNet.send(sp, new FixesNet.S5SkinUpdate(other.getUUID(), v.url(), v.sha256(), v.model()));
        }
        SkinEntry mine = ACTIVE.get(sp.getUUID());
        if (mine != null) {
            FixesNet.S5SkinUpdate pkt = new FixesNet.S5SkinUpdate(sp.getUUID(), mine.url(), mine.sha256(), mine.model());
            for (ServerPlayer other : sp.getServer().getPlayerList().getPlayers()) if (other != sp) FixesNet.send(other, pkt);
        }
        // Всегда актуализируем скин вошедшего игрока с локальной панели (после перезапуска сервера ACTIVE пуста).
        fetchPlayerSkin(sp.getServer(), sp.getUUID());
    }

    /** Асинхронно запрашивает активный скин одного игрока с локального s5panel и рассылает всем при отличии. */
    private static void fetchPlayerSkin(MinecraftServer server, UUID uuid) {
        if (server == null || uuid == null) return;
        String panelUrl = FixesConfig.S5_PANEL_LOCAL_URL.get();
        String base = FixesConfig.S5_SKIN_BASE_URL.get();
        if (panelUrl == null || panelUrl.isBlank() || base == null || base.isBlank()) return;
        String queryUrl = (panelUrl.endsWith("/") ? panelUrl.substring(0, panelUrl.length() - 1) : panelUrl)
                + "/api/internal/skins?uuids=" + uuid;
        CompletableFuture.runAsync(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) URI.create(queryUrl).toURL().openConnection();
                conn.setConnectTimeout(3000);
                conn.setReadTimeout(4000);
                if (conn.getResponseCode() != 200) {
                    conn.disconnect();
                    return;
                }
                String body;
                try (InputStream in = conn.getInputStream()) {
                    body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                } finally {
                    conn.disconnect();
                }
                JsonObject root = JsonParser.parseString(body).getAsJsonObject();
                JsonObject skinsObj = root.has("skins") && root.get("skins").isJsonObject()
                        ? root.getAsJsonObject("skins") : null;
                if (skinsObj == null || !skinsObj.has(uuid.toString())) return;
                JsonObject info = skinsObj.getAsJsonObject(uuid.toString());
                String sha = info.get("sha256").getAsString().toLowerCase();
                String mdl = "slim".equalsIgnoreCase(info.get("model").getAsString()) ? "slim" : "default";
                if (!SHA256_RE.matcher(sha).matches()) return;
                server.execute(() -> applyFromPanel(server, uuid, sha, mdl));
            } catch (Exception ex) {
                RpFixes.LOGGER.warn("S5LiveSkins: не удалось получить скин {} при входе: {}", uuid, ex.getMessage());
            }
        });
    }

    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        REFRESH_COOLDOWN.remove(e.getEntity().getUUID());
    }

    public static void applyFromPanel(MinecraftServer server, UUID uuid, String sha256, String model) {
        if (server == null || uuid == null || sha256 == null || !SHA256_RE.matcher(sha256.toLowerCase()).matches()) return;
        String base = FixesConfig.S5_SKIN_BASE_URL.get();
        if (base == null || base.isBlank()) return;
        String sha = sha256.toLowerCase();
        String normModel = "slim".equalsIgnoreCase(model) ? "slim" : "default";
        String url = (base.endsWith("/") ? base : base + "/") + sha + ".png";
        SkinEntry entry = new SkinEntry(url, sha, normModel);
        SkinEntry old = ACTIVE.put(uuid, entry);
        if (!entry.equals(old)) {
            broadcast(server, uuid, entry);
        }
    }

    /** Проверяет обновления скинов для всех онлайн-игроков через локальный s5panel /api/internal/skins. */
    public static void refreshAllOnline(MinecraftServer server, ServerPlayer requester) {
        if (server == null) return;
        String panelUrl = FixesConfig.S5_PANEL_LOCAL_URL.get();
        if (panelUrl == null || panelUrl.isBlank()) {
            if (requester != null) requester.sendSystemMessage(Component.literal("Сервер скинов не настроен."));
            return;
        }
        List<ServerPlayer> players = new ArrayList<>(server.getPlayerList().getPlayers());
        if (players.isEmpty()) return;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < players.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(players.get(i).getUUID());
        }
        String queryUrl = (panelUrl.endsWith("/") ? panelUrl.substring(0, panelUrl.length() - 1) : panelUrl)
                + "/api/internal/skins?uuids=" + sb;
        CompletableFuture.runAsync(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) URI.create(queryUrl).toURL().openConnection();
                conn.setConnectTimeout(3000);
                conn.setReadTimeout(4000);
                if (conn.getResponseCode() != 200) {
                    conn.disconnect();
                    return;
                }
                String body;
                try (InputStream in = conn.getInputStream()) {
                    body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                } finally {
                    conn.disconnect();
                }
                JsonObject root = JsonParser.parseString(body).getAsJsonObject();
                JsonObject skinsObj = root.has("skins") && root.get("skins").isJsonObject()
                        ? root.getAsJsonObject("skins") : new JsonObject();
                server.execute(() -> {
                    int updated = 0;
                    String base = FixesConfig.S5_SKIN_BASE_URL.get();
                    if (base == null || base.isBlank()) return;
                    String prefix = base.endsWith("/") ? base : base + "/";
                    for (Map.Entry<String, JsonElement> en : skinsObj.entrySet()) {
                        try {
                            UUID uid = UUID.fromString(en.getKey());
                            JsonObject info = en.getValue().getAsJsonObject();
                            String sha = info.get("sha256").getAsString().toLowerCase();
                            String mdl = "slim".equalsIgnoreCase(info.get("model").getAsString()) ? "slim" : "default";
                            if (!SHA256_RE.matcher(sha).matches()) continue;
                            SkinEntry next = new SkinEntry(prefix + sha + ".png", sha, mdl);
                            SkinEntry prev = ACTIVE.get(uid);
                            if (!next.equals(prev)) {
                                ACTIVE.put(uid, next);
                                broadcast(server, uid, next);
                                updated++;
                            }
                        } catch (Exception ignored) {}
                    }
                    if (requester != null) {
                        requester.sendSystemMessage(Component.literal(
                                updated > 0 ? ("Обновлено скинов: " + updated) : "Все скины на сервере уже актуальны."));
                    }
                });
            } catch (Exception ex) {
                RpFixes.LOGGER.warn("S5LiveSkins: ошибка /skin refresh: {}", ex.getMessage());
                if (requester != null) {
                    server.execute(() -> requester.sendSystemMessage(Component.literal("Не удалось связаться с панелью скинов.")));
                }
            }
        });
    }

    private static void broadcast(MinecraftServer server, UUID uuid, SkinEntry entry) {
        if (server == null) return;
        FixesNet.S5SkinUpdate pkt = new FixesNet.S5SkinUpdate(uuid, entry.url(), entry.sha256(), entry.model());
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            FixesNet.send(sp, pkt);
        }
    }

    // ---------------- клиентская часть ----------------

    public static final class Client {
        private Client() {}

        public record LiveSkin(ResourceLocation location, String model) {}

        private static final Map<UUID, LiveSkin> OVERRIDES = new ConcurrentHashMap<>();
        private static final Map<String, ResourceLocation> LOADED_TEXTURES = new ConcurrentHashMap<>();
        private static final int MAX_BYTES = 2 << 20;

        public static LiveSkin get(UUID uuid) {
            return uuid != null ? OVERRIDES.get(uuid) : null;
        }

        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
            OVERRIDES.clear();
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && !LOADED_TEXTURES.isEmpty()) {
                for (ResourceLocation loc : LOADED_TEXTURES.values()) {
                    mc.getTextureManager().release(loc);
                }
                LOADED_TEXTURES.clear();
            }
        }

        public static void onUpdate(UUID uuid, String url, String sha256, String model) {
            if (uuid == null) return;
            if (url == null || url.isBlank() || sha256 == null || sha256.isBlank()) {
                OVERRIDES.remove(uuid);
                return;
            }
            if (!isAllowedUrl(url)) {
                RpFixes.LOGGER.warn("S5LiveSkins: отклонён небезопасный URL {}", url);
                return;
            }
            String normModel = "slim".equals(model) ? "slim" : "default";
            ResourceLocation cached = LOADED_TEXTURES.get(sha256);
            if (cached != null) {
                OVERRIDES.put(uuid, new LiveSkin(cached, normModel));
                return;
            }
            CompletableFuture.runAsync(() -> {
                try {
                    byte[] png = download(url);
                    if (png == null) return;
                    NativeImage img = NativeImage.read(new ByteArrayInputStream(png));
                    int w = img.getWidth();
                    int h = img.getHeight();
                    if (!((w == 64 && (h == 64 || h == 32)) || (w == 128 && h == 128))) {
                        img.close();
                        return;
                    }
                    Minecraft.getInstance().execute(() -> {
                        try {
                            ResourceLocation existing = LOADED_TEXTURES.get(sha256);
                            if (existing != null) {
                                img.close();
                                OVERRIDES.put(uuid, new LiveSkin(existing, normModel));
                                return;
                            }
                            ResourceLocation loc = new ResourceLocation(RpFixes.MODID, "live_skin/" + sha256);
                            Minecraft.getInstance().getTextureManager().register(loc, new DynamicTexture(img));
                            LOADED_TEXTURES.put(sha256, loc);
                            OVERRIDES.put(uuid, new LiveSkin(loc, normModel));
                        } catch (Exception ex) {
                            img.close();
                            RpFixes.LOGGER.warn("S5LiveSkins: ошибка регистрации текстуры {}", sha256, ex);
                        }
                    });
                } catch (Exception ex) {
                    RpFixes.LOGGER.warn("S5LiveSkins: не удалось загрузить скин {}", url, ex);
                }
            });
        }

        private static boolean isAllowedUrl(String url) {
            try {
                URI u = URI.create(url);
                String scheme = u.getScheme();
                String host = u.getHost();
                if ("https".equalsIgnoreCase(scheme)) return host != null && !host.isBlank();
                return "http".equalsIgnoreCase(scheme) && ("127.0.0.1".equals(host) || "localhost".equalsIgnoreCase(host));
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }

        private static byte[] download(String url) throws Exception {
            HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "S5LiveSkins/1.0");
            if (conn.getResponseCode() != 200) return null;
            try (InputStream in = conn.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                int total = 0;
                while ((n = in.read(buf)) != -1) {
                    total += n;
                    if (total > MAX_BYTES) return null;
                    out.write(buf, 0, n);
                }
                return out.toByteArray();
            } finally {
                conn.disconnect();
            }
        }
    }
}

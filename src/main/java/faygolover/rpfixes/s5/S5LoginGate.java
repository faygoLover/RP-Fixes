package faygolover.rpfixes.s5;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import faygolover.rpfixes.FixesConfig;
import faygolover.rpfixes.RpFixes;
import io.netty.buffer.Unpooled;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.login.ClientboundCustomQueryPacket;
import net.minecraft.network.protocol.login.ServerboundCustomQueryPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Вход S5 при подключении (с 1.7.20, заменил окно входа и заморозку S5GameAuth). Игрок ничего не вводит: пока он ещё
 * на этапе входа (в мире его нет), сервер просит у клиента токен из {@code config/s5_auth.json} — его кладёт туда
 * персональный архив сборки или {@code s5-link.bat} из панели. Панель ({@code /api/game/verify}) проверяет учётку,
 * лицензию и что ник принадлежит учётке (новый ник — заявка администратору). Истёкший токен панель меняет на новый,
 * если игрок входил на сайте: сервер передаёт его клиенту тем же путём, перезапуск игры не нужен.
 * <p>{@code s5_auth_required = false}: проверка идёт так же (привязка ников, заявки), но отказ только пишется в лог.
 * <p>Сервер: {@code mixin/vanilla/ServerLoginGateMixin}; клиент: {@code mixin/vanilla/ClientLoginQueryMixin}.
 */
public final class S5LoginGate {
    private S5LoginGate() {}

    public static final ResourceLocation ID = new ResourceLocation("rpfixes", "s5auth");
    /** Номера запросов входа: Forge нумерует свои с 0 подряд, наши далеко от них. */
    public static final int TX_ASK = 0x55350001, TX_STORE = 0x55350002;
    private static final int PROTOCOL = 1;
    private static final long REPLY_MS = 10_000, VERIFY_MS = 15_000, GRACE_MS = 12 * 3600_000L;

    private static final S5AuthCore.Limits LIMITS = new S5AuthCore.Limits(3, 30, 8);
    private static final S5AuthCore.Grace GRACE = new S5AuthCore.Grace(GRACE_MS);
    /** Ники, прошедшие проверку при входе (нижний регистр), — пока игрок онлайн. */
    private static final Set<String> VERIFIED = ConcurrentHashMap.newKeySet();
    private static volatile boolean lastRequired;

    private static final class Http { static final S5AuthCore.Panel PANEL = new S5AuthCore.Panel(Duration.ofSeconds(2), Duration.ofSeconds(8)); }

    /** Состояние одного подключения (поле в миксине). Ответ клиента приходит в потоке Netty, решение — в потоке сервера. */
    public static final class State {
        int phase; // 0 — новое, 1 — ждём ответ клиента, 2 — ждём панель, 3 — пропущен, 4 — отключён
        long askedAt;
        String ip = "";
        volatile boolean replied, noMod;
        volatile String token = "";
        CompletableFuture<S5AuthCore.Result> future;
    }

    // ---------- сервер ----------

    /** Поток сервера, из {@code handleAcceptedLogin}: true — подождать (вход отменить до следующего тика). */
    public static boolean hold(State st, Connection conn, MinecraftServer server, GameProfile profile, Consumer<Component> disconnect) {
        if (st.phase == 3) return false;
        if (st.phase == 4) return true;
        if (server == null || !server.isDedicatedServer()) { st.phase = 3; return false; }
        boolean required = FixesConfig.S5_AUTH_REQUIRED.get();
        String name = profile.getName();
        long now = System.currentTimeMillis();
        switch (st.phase) {
            case 0 -> {
                if (FixesConfig.S5_PANEL_LOCAL_URL.get().isBlank()) {
                    if (!required) { st.phase = 3; return false; }
                    RpFixes.LOGGER.error("S5 вход: s5_auth_required = true, но s5_panel_local_url пуст — вход закрыт");
                    return deny(st, disconnect, name, "no_panel", "Вход на сервер не настроен. Сообщите администрации");
                }
                st.ip = ip(conn.getRemoteAddress());
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                buf.writeVarInt(PROTOCOL);
                conn.send(new ClientboundCustomQueryPacket(TX_ASK, ID, buf));
                st.askedAt = now;
                st.phase = 1;
                return true;
            }
            case 1 -> {
                if (!st.replied) {
                    if (now - st.askedAt < REPLY_MS) return true;
                    return fail(st, disconnect, required, name, "no_reply", "Сборка не ответила на проверку входа. Обновите сборку S5");
                }
                if (st.noMod) {
                    return fail(st, disconnect, required, name, "no_mod", "Для входа нужна сборка S5 с модом RP Fixes 1.7.20 или новее. Обновите сборку");
                }
                if (st.token.isBlank()) {
                    return fail(st, disconnect, required, name, "no_token",
                            "Нет ключа входа. Скачайте s5-link.bat в разделе «Учётка» на departmentmc.ru");
                }
                if (!LIMITS.tryAcquire(st.ip, now)) {
                    return fail(st, disconnect, required, name, "limit", "Слишком много подключений, подождите минуту");
                }
                UUID uuid = profile.getId() != null ? profile.getId() : UUIDUtil.createOfflinePlayerUUID(name);
                String ip = st.ip;
                // Место освобождается по завершении запроса, даже если игрок отключился и тиков входа больше не будет
                st.future = Http.PANEL.verify(FixesConfig.S5_PANEL_LOCAL_URL.get(), st.token, uuid, name, ip)
                        .whenComplete((r, e) -> LIMITS.release(ip));
                st.phase = 2;
                return true;
            }
            case 2 -> {
                S5AuthCore.Result r;
                if (st.future.isDone()) {
                    r = st.future.join();
                } else if (now - st.askedAt < REPLY_MS + VERIFY_MS) {
                    return true;
                } else {
                    r = new S5AuthCore.Result(S5AuthCore.Kind.UNAVAILABLE, "unavailable", "", "таймаут");
                }
                return decide(st, conn, disconnect, required, name, r, now);
            }
            default -> { return false; }
        }
    }

    private static boolean decide(State st, Connection conn, Consumer<Component> disconnect, boolean required, String name,
                                  S5AuthCore.Result r, long now) {
        switch (r.kind()) {
            case OK -> {
                String tok = r.token().isBlank() ? st.token : r.token();
                if (!tok.equals(st.token)) {
                    // Панель выдала новый токен (обмен истёкшего): клиент сохранит его, ответа не ждём —
                    // он пришёл бы уже после перехода соединения в игру.
                    FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                    buf.writeVarInt(PROTOCOL);
                    buf.writeUtf(tok, 256);
                    conn.send(new ClientboundCustomQueryPacket(TX_STORE, ID, buf));
                    RpFixes.LOGGER.info("S5 вход: {} — выдан новый токен", name);
                }
                GRACE.remember(name, tok, now);
                VERIFIED.add(name.toLowerCase(Locale.ROOT));
                RpFixes.LOGGER.info("S5 вход: {} ({}) подтверждён", name, st.ip);
                st.phase = 3;
                return false;
            }
            case DENIED -> { return fail(st, disconnect, required, name, r.code(), r.message()); }
            default -> {
                if (GRACE.allows(name, st.token, now)) {
                    RpFixes.LOGGER.warn("S5 вход: панель недоступна ({}), {} пущен по недавней проверке", r.message(), name);
                    VERIFIED.add(name.toLowerCase(Locale.ROOT));
                    st.phase = 3;
                    return false;
                }
                RpFixes.LOGGER.warn("S5 вход: панель недоступна ({})", r.message());
                return fail(st, disconnect, required, name, "unavailable", "Сервер входа недоступен, попробуйте через пару минут");
            }
        }
    }

    /** Отказ: при required — кик с текстом, иначе только запись в лог и вход как обычно. */
    private static boolean fail(State st, Consumer<Component> disconnect, boolean required, String name, String code, String msg) {
        if (!required) {
            RpFixes.LOGGER.info("S5 вход (не обязателен): {} ({}) не прошёл бы: {}", name, st.ip, code);
            st.phase = 3;
            return false;
        }
        return deny(st, disconnect, name, code, msg);
    }

    private static boolean deny(State st, Consumer<Component> disconnect, String name, String code, String msg) {
        RpFixes.LOGGER.info("S5 вход: {} ({}) не пущен: {}", name, st.ip, code);
        st.phase = 4;
        disconnect.accept(Component.literal(msg));
        return true;
    }

    /** Поток Netty: ответ клиента на наш запрос. true — пакет наш, дальше не передавать. */
    public static boolean onReply(State st, ServerboundCustomQueryPacket p) {
        int tx = p.getTransactionId();
        if (tx == TX_STORE) return true;
        if (tx != TX_ASK || st.replied) return tx == TX_ASK;
        FriendlyByteBuf data = p.getData();
        if (data == null) {
            st.noMod = true;
        } else {
            try {
                data.readVarInt();
                st.token = data.readUtf(256).trim();
            } catch (RuntimeException e) {
                st.token = "";
            }
        }
        st.replied = true;
        return true;
    }

    private static String ip(SocketAddress a) {
        if (a instanceof InetSocketAddress in && in.getAddress() != null) return in.getAddress().getHostAddress();
        return String.valueOf(a);
    }

    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() != null) VERIFIED.remove(e.getEntity().getGameProfile().getName().toLowerCase(Locale.ROOT));
    }

    /** Запоминает значение s5_auth_required при загрузке конфига, чтобы заметить включение посреди работы. */
    public static void onConfigLoad(ModConfigEvent.Loading e) {
        if (e.getConfig().getSpec() == FixesConfig.SPEC) lastRequired = FixesConfig.S5_AUTH_REQUIRED.get();
    }

    /** Проверку включили посреди работы: кто зашёл без подтверждения — кик (решение Алекса 20.12, без предупреждения). */
    public static void onConfigReload(ModConfigEvent.Reloading e) {
        if (e.getConfig().getSpec() != FixesConfig.SPEC) return;
        boolean now = FixesConfig.S5_AUTH_REQUIRED.get(), was = lastRequired;
        lastRequired = now;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (!now || was || server == null || !server.isDedicatedServer()) return;
        server.execute(() -> {
            for (ServerPlayer sp : server.getPlayerList().getPlayers().toArray(new ServerPlayer[0])) {
                if (!VERIFIED.contains(sp.getGameProfile().getName().toLowerCase(Locale.ROOT))) {
                    RpFixes.LOGGER.info("S5 вход: включена проверка, {} без подтверждения — отключён", sp.getGameProfile().getName());
                    sp.connection.disconnect(Component.literal("Включена проверка входа S5. Подключитесь снова"));
                }
            }
        });
    }

    // ---------- клиент ----------

    /** Клиент, поток Netty: запрос сервера при подключении. true — пакет наш (ответ отправлен или не нужен). */
    public static final class Client {
        private Client() {}

        private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

        public static boolean onQuery(Connection conn, ClientboundCustomQueryPacket p) {
            if (!ID.equals(p.getIdentifier())) return false;
            FriendlyByteBuf data = p.getData();
            if (p.getTransactionId() == TX_STORE) {
                try {
                    data.readVarInt();
                    saveToken(data.readUtf(256));
                } catch (RuntimeException e) {
                    RpFixes.LOGGER.warn("S5 вход: не удалось прочитать новый токен: {}", e.toString());
                }
                return true; // без ответа: сервер его не ждёт
            }
            FriendlyByteBuf out = new FriendlyByteBuf(Unpooled.buffer());
            out.writeVarInt(PROTOCOL);
            out.writeUtf(readToken(), 256);
            conn.send(new ServerboundCustomQueryPacket(p.getTransactionId(), out));
            return true;
        }

        private static Path file() { return FMLPaths.CONFIGDIR.get().resolve("s5_auth.json"); }

        static String readToken() {
            try {
                Path f = file();
                if (!Files.exists(f)) return "";
                JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
                String t = o.has("token") && o.get("token").isJsonPrimitive() ? o.get("token").getAsString().trim() : "";
                return t.length() <= 256 ? t : "";
            } catch (Exception e) {
                RpFixes.LOGGER.warn("S5 вход: не удалось прочитать s5_auth.json: {}", e.toString());
                return "";
            }
        }

        static void saveToken(String token) {
            if (token == null || token.isBlank()) return;
            try {
                Path f = file();
                JsonObject o = new JsonObject();
                if (Files.exists(f)) {
                    try { o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject(); }
                    catch (Exception ignored) { o = new JsonObject(); }
                }
                o.addProperty("token", token.trim());
                Files.createDirectories(f.getParent());
                Path tmp = f.resolveSibling("s5_auth.json.tmp");
                Files.writeString(tmp, GSON.toJson(o), StandardCharsets.UTF_8);
                Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                RpFixes.LOGGER.info("S5 вход: сохранён новый токен");
            } catch (Exception e) {
                RpFixes.LOGGER.warn("S5 вход: не удалось сохранить s5_auth.json: {}", e.toString());
            }
        }
    }
}

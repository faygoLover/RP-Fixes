package faygolover.rpfixes.s5;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import faygolover.rpfixes.FixesConfig;
import faygolover.rpfixes.FixesNet;
import faygolover.rpfixes.RpFixes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Авторизация через наш мод S5 (работает и с Offline, и с Ely.by профилем в PineconeMC/Prism).
 * Клиент автоматически отправляет токен из config/s5_auth.json; если токена нет или он недействителен,
 * открывается окно S5AuthScreen с логином и паролем от departmentmc.ru.
 */
public final class S5GameAuth {
    private S5GameAuth() {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Set<UUID> VERIFIED = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, double[]> FROZEN_POS = new ConcurrentHashMap<>();

    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        VERIFIED.remove(sp.getUUID());
        boolean required = FixesConfig.S5_AUTH_REQUIRED.get();
        if (required) {
            FROZEN_POS.put(sp.getUUID(), new double[]{sp.getX(), sp.getY(), sp.getZ()});
        }
        FixesNet.send(sp, new FixesNet.S5AuthChallenge(required, ""));
    }

    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() != null) {
            VERIFIED.remove(e.getEntity().getUUID());
            FROZEN_POS.remove(e.getEntity().getUUID());
        }
    }

    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer sp)) return;
        if (!FixesConfig.S5_AUTH_REQUIRED.get() || VERIFIED.contains(sp.getUUID())) return;
        double[] pos = FROZEN_POS.get(sp.getUUID());
        if (pos != null && sp.distanceToSqr(pos[0], pos[1], pos[2]) > 0.25) {
            sp.teleportTo(pos[0], pos[1], pos[2]);
        }
    }

    public static void onInteract(PlayerInteractEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && FixesConfig.S5_AUTH_REQUIRED.get() && !VERIFIED.contains(sp.getUUID())) {
            if (e.isCancelable()) e.setCanceled(true);
        }
    }

    public static void onSubmit(ServerPlayer sp, String token, String login, String password) {
        MinecraftServer server = sp.getServer();
        if (server == null) return;
        String panelUrl = FixesConfig.S5_PANEL_LOCAL_URL.get();
        if (panelUrl == null || panelUrl.isBlank()) {
            VERIFIED.add(sp.getUUID());
            FROZEN_POS.remove(sp.getUUID());
            FixesNet.send(sp, new FixesNet.S5AuthResult(true, token, "OK"));
            return;
        }
        String endpoint = (panelUrl.endsWith("/") ? panelUrl.substring(0, panelUrl.length() - 1) : panelUrl)
                + "/api/game/verify";
        JsonObject req = new JsonObject();
        req.addProperty("mc_uuid", sp.getUUID().toString());
        req.addProperty("mc_username", sp.getGameProfile().getName());
        if (token != null && !token.isBlank()) {
            req.addProperty("token", token.trim());
        } else {
            req.addProperty("login", login != null ? login.trim() : "");
            req.addProperty("password", password != null ? password : "");
        }
        byte[] payload = req.toString().getBytes(StandardCharsets.UTF_8);

        CompletableFuture.runAsync(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) URI.create(endpoint).toURL().openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setConnectTimeout(4000);
                conn.setReadTimeout(6000);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream out = conn.getOutputStream()) {
                    out.write(payload);
                }
                int code = conn.getResponseCode();
                InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                String respBody = in != null ? new String(in.readAllBytes(), StandardCharsets.UTF_8) : "{}";
                conn.disconnect();

                JsonObject res = JsonParser.parseString(respBody).getAsJsonObject();
                boolean ok = code == 200 && res.has("ok") && res.get("ok").getAsBoolean();
                String newTok = res.has("token") && !res.get("token").isJsonNull() ? res.get("token").getAsString() : "";
                String err = res.has("error") && !res.get("error").isJsonNull() ? res.get("error").getAsString() : "Ошибка входа";
                String sha = res.has("skin_sha256") && !res.get("skin_sha256").isJsonNull() ? res.get("skin_sha256").getAsString() : "";
                String mdl = res.has("skin_model") && !res.get("skin_model").isJsonNull() ? res.get("skin_model").getAsString() : "classic";

                server.execute(() -> {
                    if (sp.hasDisconnected()) return;
                    if (ok) {
                        VERIFIED.add(sp.getUUID());
                        FROZEN_POS.remove(sp.getUUID());
                        FixesNet.send(sp, new FixesNet.S5AuthResult(true, newTok, "Вход выполнен"));
                        if (!sha.isBlank()) {
                            S5LiveSkins.applyFromPanel(server, sp.getUUID(), sha, mdl);
                        }
                    } else {
                        FixesNet.send(sp, new FixesNet.S5AuthResult(false, "", err));
                    }
                });
            } catch (Exception ex) {
                RpFixes.LOGGER.warn("S5GameAuth: ошибка связи с панелью: {}", ex.getMessage());
                server.execute(() -> {
                    if (!sp.hasDisconnected()) {
                        FixesNet.send(sp, new FixesNet.S5AuthResult(false, "", "Нет связи с сервером авторизации."));
                    }
                });
            }
        });
    }

    // ---------------- клиентская часть ----------------

    public static final class Client {
        private Client() {}

        private static boolean requiredFlag = false;
        private static boolean triedAutoToken = false;

        private static Path authFile() {
            return FMLPaths.CONFIGDIR.get().resolve("s5_auth.json");
        }

        private static String readSavedToken() {
            try {
                Path p = authFile();
                if (!Files.exists(p)) return "";
                JsonObject obj = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                return obj.has("token") && !obj.get("token").isJsonNull() ? obj.get("token").getAsString().trim() : "";
            } catch (Exception ex) {
                return "";
            }
        }

        private static void saveToken(String token) {
            if (token == null || token.isBlank()) return;
            try {
                Path p = authFile();
                JsonObject obj = Files.exists(p)
                        ? JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject()
                        : new JsonObject();
                obj.addProperty("token", token);
                Files.createDirectories(p.getParent());
                Files.writeString(p, GSON.toJson(obj), StandardCharsets.UTF_8);
            } catch (Exception ex) {
                RpFixes.LOGGER.warn("S5GameAuth: не удалось сохранить s5_auth.json: {}", ex.getMessage());
            }
        }

        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
            requiredFlag = false;
            triedAutoToken = false;
        }

        public static void onChallenge(boolean required, String message) {
            requiredFlag = required;
            String tok = readSavedToken();
            if (!tok.isBlank() && !triedAutoToken) {
                triedAutoToken = true;
                FixesNet.CHANNEL.sendToServer(new FixesNet.S5AuthSubmit(tok, "", ""));
                return;
            }
            if (required) {
                Minecraft.getInstance().setScreen(new S5AuthScreen(message));
            }
        }

        public static void onResult(boolean ok, String newToken, String message) {
            Minecraft mc = Minecraft.getInstance();
            if (ok) {
                saveToken(newToken);
                if (mc.screen instanceof S5AuthScreen) {
                    mc.setScreen(null);
                }
                return;
            }
            if (requiredFlag) {
                if (mc.screen instanceof S5AuthScreen scr) {
                    scr.setError(message);
                } else {
                    mc.setScreen(new S5AuthScreen(message));
                }
            }
        }

        public static final class S5AuthScreen extends Screen {
            private EditBox loginBox;
            private EditBox passBox;
            private Button submitBtn;
            private String errorMsg;

            public S5AuthScreen(String errorMsg) {
                super(Component.literal("Вход в Департамент S5"));
                this.errorMsg = errorMsg != null ? errorMsg : "";
            }

            public void setError(String msg) {
                this.errorMsg = msg != null ? msg : "";
                if (submitBtn != null) submitBtn.active = true;
            }

            @Override
            public boolean shouldCloseOnEsc() {
                return !requiredFlag;
            }

            @Override
            protected void init() {
                int cx = this.width / 2;
                int cy = this.height / 2;
                loginBox = new EditBox(this.font, cx - 100, cy - 30, 200, 20, Component.literal("Логин"));
                loginBox.setHint(Component.literal("Логин departmentmc.ru"));
                passBox = new EditBox(this.font, cx - 100, cy - 2, 200, 20, Component.literal("Пароль"));
                passBox.setHint(Component.literal("Пароль"));
                passBox.setFormatter((s, i) -> Component.literal("*".repeat(s.length())).getVisualOrderText());
                submitBtn = Button.builder(Component.literal("Войти"), b -> {
                    b.active = false;
                    errorMsg = "Проверка...";
                    FixesNet.CHANNEL.sendToServer(new FixesNet.S5AuthSubmit("", loginBox.getValue(), passBox.getValue()));
                }).bounds(cx - 100, cy + 28, 200, 20).build();
                addRenderableWidget(loginBox);
                addRenderableWidget(passBox);
                addRenderableWidget(submitBtn);
                setInitialFocus(loginBox);
            }

            @Override
            public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
                this.renderBackground(g);
                int cx = this.width / 2;
                int cy = this.height / 2;
                g.drawCenteredString(this.font, this.title, cx, cy - 58, 0xFFFFFF);
                g.drawCenteredString(this.font, Component.literal("Введите логин и пароль от сайта departmentmc.ru"), cx, cy - 45, 0xAAAAAA);
                if (!errorMsg.isBlank()) {
                    g.drawCenteredString(this.font, Component.literal(errorMsg), cx, cy + 56, 0xFF6B6B);
                }
                super.render(g, mouseX, mouseY, partialTick);
            }
        }
    }
}

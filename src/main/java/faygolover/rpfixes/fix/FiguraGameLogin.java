package faygolover.rpfixes.fix;

import com.google.gson.JsonObject;
import faygolover.rpfixes.FixesConfig;
import faygolover.rpfixes.FixesNet;
import faygolover.rpfixes.RpFixes;
import net.minecraft.server.level.ServerPlayer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Figura: вход на наш бэкенд через игровой сервер, сторона сервера (клиент — {@link FiguraLoginClient}).
 * Клиент без аккаунта Ely.by или Mojang присылает номер входа, который ему выдал бэкенд. Сервер передаёт этот номер
 * и ник из самого соединения скрипту входа ({@code S5 Packs/panel/sculptor/s5figura_auth.py}) на той же машине.
 * Ник из пакета не берётся, поэтому войти можно только под тем, под кем играешь.
 */
public final class FiguraGameLogin {
    private FiguraGameLogin() {}

    private static final Pattern LOGIN_ID = Pattern.compile("[0-9A-Za-z]{16,64}");
    private static final long COOLDOWN_MS = 2000;
    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();

    /** Поток сервера: игрок просит подтвердить вход {@code loginId}. */
    public static void onRequest(ServerPlayer sp, String loginId) {
        String url = FixesConfig.FIGURA_LOGIN_BRIDGE.get();
        if (url.isBlank() || !sp.server.isDedicatedServer() || !LOGIN_ID.matcher(loginId).matches()) {
            FixesNet.send(sp, new FixesNet.FiguraLoginReply(loginId, false));
            return;
        }
        long now = System.currentTimeMillis();
        LAST.values().removeIf(t -> now - t >= COOLDOWN_MS);
        if (LAST.putIfAbsent(sp.getUUID(), now) != null) {
            FixesNet.send(sp, new FixesNet.FiguraLoginReply(loginId, false));
            return;
        }
        confirm(url, sp.getGameProfile().getName(), loginId).thenAcceptAsync(
                ok -> FixesNet.send(sp, new FixesNet.FiguraLoginReply(loginId, ok)), sp.server);
    }

    /** Передать скрипту входа «этот ник сейчас в игре и начал вход loginId». Ошибки связи — false. */
    public static CompletableFuture<Boolean> confirm(String url, String name, String loginId) {
        try {
            JsonObject body = new JsonObject();
            body.addProperty("username", name);
            body.addProperty("serverId", loginId);
            HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(4))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
            return Http.CLIENT.sendAsync(req, HttpResponse.BodyHandlers.discarding()).handle((r, e) -> {
                if (e == null && r.statusCode() == 204) return true;
                RpFixes.LOGGER.warn("Figura: скрипт входа не принял {}: {}", name, e != null ? e.toString() : r.statusCode());
                return false;
            });
        } catch (IllegalArgumentException e) {
            RpFixes.LOGGER.warn("Figura: неверный адрес figura_login_bridge: {}", e.getMessage());
            return CompletableFuture.completedFuture(false);
        }
    }

    /** Создаётся при первом входе: на клиенте не нужен. */
    private static final class Http {
        static final HttpClient CLIENT = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2)).build();
    }
}

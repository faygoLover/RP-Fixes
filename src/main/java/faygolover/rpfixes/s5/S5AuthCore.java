package faygolover.rpfixes.s5;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Вход S5 без классов Minecraft (проверяется JUnit с заглушкой панели): запрос к {@code /api/game/verify},
 * пределы частоты и «запас» на случай недоступной панели. Где это вызывается — {@link S5LoginGate}.
 */
public final class S5AuthCore {
    private S5AuthCore() {}

    public enum Kind { OK, DENIED, UNAVAILABLE }

    /** Итог проверки. {@code token} — действующий токен (при обмене истёкшего — новый), {@code message} — текст кика. */
    public record Result(Kind kind, String code, String token, String message) {
        static Result unavailable(String why) { return new Result(Kind.UNAVAILABLE, "unavailable", "", why); }
    }

    // ---------- панель ----------

    public static final class Panel {
        private final HttpClient client;
        private final Duration timeout;

        public Panel(Duration connect, Duration timeout) {
            this.client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(connect).build();
            this.timeout = timeout;
        }

        /** Спросить панель. Не бросает: ошибки связи, 5xx и мусор в ответе — {@link Kind#UNAVAILABLE}. */
        public CompletableFuture<Result> verify(String baseUrl, String token, UUID uuid, String name, String ip) {
            String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
            JsonObject body = new JsonObject();
            body.addProperty("token", token);
            body.addProperty("mc_uuid", uuid.toString());
            body.addProperty("mc_username", name);
            body.addProperty("client_ip", ip);
            HttpRequest req;
            try {
                req = HttpRequest.newBuilder(URI.create(base + "/api/game/verify")).timeout(timeout)
                        .header("Content-Type", "application/json; charset=utf-8")
                        .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8)).build();
            } catch (IllegalArgumentException e) {
                return CompletableFuture.completedFuture(Result.unavailable("неверный адрес панели: " + e.getMessage()));
            }
            return client.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    .handle((r, e) -> e != null ? Result.unavailable(e.toString()) : parse(r.statusCode(), r.body()));
        }
    }

    static Result parse(int status, String body) {
        if (status >= 500) return Result.unavailable("HTTP " + status);
        JsonObject o;
        try {
            JsonElement el = JsonParser.parseString(body == null ? "" : body);
            if (!el.isJsonObject()) return Result.unavailable("HTTP " + status + ", ответ не JSON");
            o = el.getAsJsonObject();
        } catch (RuntimeException e) {
            return Result.unavailable("HTTP " + status + ", ответ не JSON");
        }
        String token = str(o, "token");
        if (status == 200 && o.has("ok") && o.get("ok").isJsonPrimitive() && o.get("ok").getAsBoolean()) {
            return new Result(Kind.OK, "ok", token, "");
        }
        if (status >= 400) {
            String code = str(o, "code");
            String msg = str(o, "error");
            return new Result(Kind.DENIED, code.isEmpty() ? "denied" : code, token, msg.isEmpty() ? "Вход не подтверждён" : msg);
        }
        return Result.unavailable("HTTP " + status);
    }

    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
    }

    // ---------- пределы ----------

    /** Пределы одновременных проверок и частоты по IP. Потокобезопасно. */
    public static final class Limits {
        private final int perIpConcurrent, perIpPerMinute, globalConcurrent;
        private final Map<String, int[]> active = new HashMap<>();
        private final Map<String, long[]> recent = new HashMap<>();
        private int total;

        public Limits(int perIpConcurrent, int perIpPerMinute, int globalConcurrent) {
            this.perIpConcurrent = perIpConcurrent;
            this.perIpPerMinute = perIpPerMinute;
            this.globalConcurrent = globalConcurrent;
        }

        /** Занять место под проверку; false — предел (место не занято, release не нужен). */
        public synchronized boolean tryAcquire(String ip, long nowMs) {
            if (total >= globalConcurrent) return false;
            int[] a = active.computeIfAbsent(ip, k -> new int[1]);
            if (a[0] >= perIpConcurrent) return false;
            long[] times = recent.computeIfAbsent(ip, k -> new long[perIpPerMinute]);
            int free = -1;
            for (int i = 0; i < times.length; i++) {
                if (nowMs - times[i] >= 60_000) { free = i; break; }
            }
            if (free < 0) return false;
            times[free] = nowMs;
            a[0]++;
            total++;
            return true;
        }

        public synchronized void release(String ip) {
            int[] a = active.get(ip);
            if (a != null && a[0] > 0) {
                a[0]--;
                total--;
            }
            if (recent.size() > 4096) recent.clear(); // защита от роста карты при переборе адресов
            if (a != null && a[0] == 0) active.remove(ip);
        }
    }

    // ---------- запас на недоступную панель ----------

    /** Кого панель подтвердила недавно: при недоступной панели их пускают с тем же ником и токеном. */
    public static final class Grace {
        private final long windowMs;
        private final Map<String, Long> seen = new ConcurrentHashMap<>();

        public Grace(long windowMs) { this.windowMs = windowMs; }

        public void remember(String name, String token, long nowMs) {
            seen.put(key(name, token), nowMs);
            if (seen.size() > 8192) seen.values().removeIf(t -> nowMs - t >= windowMs);
        }

        public boolean allows(String name, String token, long nowMs) {
            Long t = seen.get(key(name, token));
            return t != null && nowMs - t < windowMs;
        }

        public void forgetAll() { seen.clear(); }

        private static String key(String name, String token) {
            try {
                byte[] h = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
                return name.toLowerCase(Locale.ROOT) + ":" + HexFormat.of().formatHex(h);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }
    }
}

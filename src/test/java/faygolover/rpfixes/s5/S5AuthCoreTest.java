package faygolover.rpfixes.s5;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Вход S5 против заглушки панели: разбор ответов, недоступная панель, таймаут, пределы, запас. */
class S5AuthCoreTest {
    private HttpServer srv;
    private String base;
    private final AtomicReference<String> lastBody = new AtomicReference<>("");
    private volatile int status = 200;
    private volatile String reply = "{}";
    private volatile long delayMs;

    @BeforeEach
    void start() throws Exception {
        srv = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        srv.createContext("/api/game/verify", ex -> {
            lastBody.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            try { if (delayMs > 0) Thread.sleep(delayMs); } catch (InterruptedException ignored) {}
            byte[] b = reply.getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(status, b.length);
            try (OutputStream o = ex.getResponseBody()) { o.write(b); }
        });
        srv.start();
        base = "http://127.0.0.1:" + srv.getAddress().getPort() + "/";
    }

    @AfterEach
    void stop() { srv.stop(0); }

    private S5AuthCore.Result call(Duration timeout) {
        return new S5AuthCore.Panel(Duration.ofSeconds(1), timeout)
                .verify(base, "tok123", UUID.fromString("00000000-0000-0000-0000-000000000001"), "Nick", "10.0.0.5").join();
    }

    private S5AuthCore.Result call() { return call(Duration.ofSeconds(3)); }

    @Test
    void okSendsAllFieldsAndKeepsToken() {
        reply = "{\"ok\":true,\"token\":\"tok123\"}";
        S5AuthCore.Result r = call();
        assertEquals(S5AuthCore.Kind.OK, r.kind());
        assertEquals("tok123", r.token());
        String b = lastBody.get();
        assertTrue(b.contains("\"token\":\"tok123\"") && b.contains("\"mc_username\":\"Nick\"")
                && b.contains("\"client_ip\":\"10.0.0.5\"") && b.contains("00000000-0000-0000-0000-000000000001"), b);
    }

    @Test
    void refreshedTokenIsReturned() {
        reply = "{\"ok\":true,\"token\":\"newtok\"}";
        assertEquals("newtok", call().token());
    }

    @Test
    void deniedCarriesCodeAndMessage() {
        status = 403;
        reply = "{\"ok\":false,\"code\":\"name_pending\",\"error\":\"Ник Nick ждёт подтверждения администратора\"}";
        S5AuthCore.Result r = call();
        assertEquals(S5AuthCore.Kind.DENIED, r.kind());
        assertEquals("name_pending", r.code());
        assertEquals("Ник Nick ждёт подтверждения администратора", r.message());
        status = 429;
        reply = "{\"ok\":false,\"code\":\"throttled\",\"error\":\"Слишком много попыток\"}";
        assertEquals("throttled", call().code());
    }

    @Test
    void serverErrorAndGarbageAreUnavailable() {
        status = 500;
        reply = "oops";
        assertEquals(S5AuthCore.Kind.UNAVAILABLE, call().kind());
        status = 403;
        reply = "<html>nginx</html>";
        assertEquals(S5AuthCore.Kind.UNAVAILABLE, call().kind());
        status = 200;
        reply = "{\"ok\":false}";
        assertEquals(S5AuthCore.Kind.UNAVAILABLE, call().kind());
    }

    @Test
    void timeoutAndRefusedAreUnavailable() {
        delayMs = 1500;
        reply = "{\"ok\":true}";
        assertEquals(S5AuthCore.Kind.UNAVAILABLE, call(Duration.ofMillis(300)).kind());
        srv.stop(0);
        assertEquals(S5AuthCore.Kind.UNAVAILABLE, call().kind());
        assertEquals(S5AuthCore.Kind.UNAVAILABLE, new S5AuthCore.Panel(Duration.ofSeconds(1), Duration.ofSeconds(1))
                .verify("not a url", "t", UUID.randomUUID(), "N", "1.1.1.1").join().kind());
    }

    @Test
    void limitsPerIpConcurrentPerMinuteAndGlobal() {
        S5AuthCore.Limits l = new S5AuthCore.Limits(1, 3, 2);
        long t = 1_000_000;
        assertTrue(l.tryAcquire("a", t));
        assertFalse(l.tryAcquire("a", t), "второй одновременный с того же IP");
        assertTrue(l.tryAcquire("b", t));
        assertFalse(l.tryAcquire("c", t), "общий предел");
        l.release("a");
        l.release("b");
        assertTrue(l.tryAcquire("a", t + 1)); l.release("a");
        assertTrue(l.tryAcquire("a", t + 2)); l.release("a");
        assertFalse(l.tryAcquire("a", t + 3), "больше 3 в минуту");
        assertTrue(l.tryAcquire("a", t + 60_001), "через минуту снова можно");
        l.release("a");
        l.release("zzz"); // лишний release не ломает счёт
        assertTrue(l.tryAcquire("x", t + 60_002));
        assertTrue(l.tryAcquire("y", t + 60_002));
    }

    @Test
    void graceMatchesNameCaseInsensitiveAndTokenWithinWindow() {
        S5AuthCore.Grace g = new S5AuthCore.Grace(1000);
        g.remember("Nick", "tok", 0);
        assertTrue(g.allows("nick", "tok", 999));
        assertFalse(g.allows("nick", "tok", 1000));
        assertFalse(g.allows("nick", "other", 10));
        assertFalse(g.allows("Other", "tok", 10));
    }
}

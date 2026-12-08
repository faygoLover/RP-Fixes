package faygolover.rpfixes.fix;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.exceptions.AuthenticationException;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import faygolover.rpfixes.FixesConfig;
import faygolover.rpfixes.FixesNet;
import faygolover.rpfixes.RpFixes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.figuramc.figura.config.Configs;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Figura 0.1.6, клиент, только для нашего бэкенда ({@code figura_game_login_host}):
 * <ul>
 * <li>вход: не прошёл через Ely.by или Mojang (офлайн-профиль) — подтвердить через игровой сервер ({@link FiguraGameLogin});</li>
 * <li>UUID версии 3: сервер S5 в offline-mode, у всех игроков такие UUID, а Figura их отбрасывала и не запрашивала
 * чужие аватары вообще.</li>
 * </ul>
 */
public final class FiguraLoginClient {
    private FiguraLoginClient() {}

    private record Pending(String loginId, CompletableFuture<Boolean> reply) {}
    private static volatile Pending pending;

    private static boolean ourBackend() {
        String host = FixesConfig.FIGURA_GAME_LOGIN_HOST.get();
        return !host.isBlank() && host.equalsIgnoreCase(String.valueOf(Configs.SERVER_IP.value).trim());
    }

    /** Поток Figura, не игры: здесь можно ждать. */
    public static void join(MinecraftSessionService service, GameProfile profile, String token, String loginId)
            throws AuthenticationException {
        try {
            service.joinServer(profile, token, loginId);
        } catch (AuthenticationException | RuntimeException e) {
            if (!ourBackend() || !viaGameServer(loginId)) throw e;
            RpFixes.LOGGER.info("Figura: вход подтвердил игровой сервер");
        }
    }

    private static boolean viaGameServer(String loginId) {
        Pending p = new Pending(loginId, new CompletableFuture<>());
        try {
            ClientPacketListener net = awaitConnection();
            if (net == null || !FixesNet.CHANNEL.isRemotePresent(net.getConnection())) return false;
            pending = p;
            FixesNet.CHANNEL.sendToServer(new FixesNet.FiguraLogin(loginId));
            return p.reply.get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            RpFixes.LOGGER.warn("Figura: игровой сервер не подтвердил вход: {}", e.toString());
            return false;
        } finally {
            if (pending == p) pending = null;
        }
    }

    /** Figura начинает вход, когда мир уже есть, а игрока (и соединения у него) ещё нет. В меню не ждём. */
    private static ClientPacketListener awaitConnection() throws InterruptedException {
        Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < 100 && mc.level != null; i++) {
            ClientPacketListener net = mc.getConnection();
            if (net != null) return net;
            Thread.sleep(100);
        }
        return null;
    }

    public static void onReply(String loginId, boolean ok) {
        Pending p = pending;
        if (p != null && p.loginId.equals(loginId)) p.reply.complete(ok);
    }

    /** Версия UUID для проверок Figura «это настоящий игрок»: offline UUID (3) на нашем бэкенде — тоже игрок. */
    public static int uuidVersion(UUID id) {
        int v = id.version();
        return v == 3 && ourBackend() ? 4 : v;
    }
}

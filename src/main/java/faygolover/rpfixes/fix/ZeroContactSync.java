package faygolover.rpfixes.fix;

import faygolover.rpfixes.FixesConfig;
import faygolover.rpfixes.RpFixes;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * ZeroContact: последнее отправленное игроку значение выносливости и её «вкл/выкл». Пакет — SyncStaminaPacket
 * (до build-79 {@code network.NetworkHandler$SyncStaminaPacket}, с build-79 {@code network.s2c.SyncStaminaPacket}),
 * поля {@code stamina}/{@code enabled} читаем отражением. Не нашли полей — пакет просто уходит, как у мода.
 */
public final class ZeroContactSync {
    private ZeroContactSync() {}

    private record Sent(float stamina, boolean enabled) {}
    private record Fields(Field stamina, Field enabled) {}
    private static final Map<ServerPlayer, Sent> LAST = new WeakHashMap<>();
    private static final ClassValue<Fields> FIELDS = new ClassValue<>() {
        @Override
        protected Fields computeValue(Class<?> c) {
            if (!c.getName().startsWith("net.zerocontact.") || !c.getName().endsWith("SyncStaminaPacket")) return null;
            try {
                Field s = c.getDeclaredField("stamina"), e = c.getDeclaredField("enabled");
                s.setAccessible(true);
                e.setAccessible(true);
                return new Fields(s, e);
            } catch (Throwable t) {
                RpFixes.LOGGER.warn("RP Fixes: пакет выносливости ZeroContact {} без полей stamina/enabled, шлётся как есть: {}", c.getName(), t.toString());
                return null;
            }
        }
    };

    /** false — это пакет выносливости с тем же значением, что уже ушло игроку. */
    public static boolean shouldSend(Object msg, ServerPlayer p) {
        if (msg == null || p == null || !FixesConfig.ZEROCONTACT_STAMINA_ON_CHANGE.get()) return true;
        Fields f = FIELDS.get(msg.getClass());
        if (f == null) return true;
        Sent now;
        try {
            now = new Sent(f.stamina().getFloat(msg), f.enabled().getBoolean(msg));
        } catch (Throwable t) {
            return true;
        }
        synchronized (LAST) {
            if (now.equals(LAST.get(p))) return false;
            LAST.put(p, now);
            return true;
        }
    }
}

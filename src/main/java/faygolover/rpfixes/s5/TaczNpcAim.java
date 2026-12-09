package faygolover.rpfixes.s5;

import faygolover.rpfixes.FixesConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Выбор точки прицеливания стрелков TacZ: NPCs (правило сервера S5, docs/20_hit_design.md §10).
 * Штатный ИИ всегда смотрит в глаза цели ({@code setLookAt}), поэтому прицелившийся моб попадает в голову почти 100% выстрелов.
 * Здесь на каждую очередь выбирается зона по весам из конфига (голова, грудь, живот, ноги); если она за укрытием — ближайшая видимая.
 */
public final class TaczNpcAim {
    private TaczNpcAim() {}

    /** Доли высоты цели: голова (глаза стоящего 1,62 / 1,8), грудь, живот, ноги. */
    private static final double[] HEIGHT_SHARES = {0.90, 0.67, 0.50, 0.25};
    /** Пауза между выстрелами (тики), после которой очередь считается новой и точка выбирается заново. */
    private static final long BURST_GAP_TICKS = 15L;

    private static final class BurstState {
        int targetId = -1;
        long lastTick = -1000L;
        int zone = 1;
    }

    private static final Map<Mob, BurstState> STATES = Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * Возвращает {@code float[]{pitch, yaw}} для текущего выстрела моба или {@code null}, если подмена не нужна.
     */
    @Nullable
    public static float[] aimAngles(Mob mob) {
        if (mob.level().isClientSide || !FixesConfig.TACZ_NPC_BODY_AIM.get()) return null;
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive()) return null;

        long now = mob.level().getGameTime();
        BurstState st = STATES.computeIfAbsent(mob, k -> new BurstState());
        if (st.targetId != target.getId() || now - st.lastTick > BURST_GAP_TICKS) {
            st.targetId = target.getId();
            st.zone = pickZone(mob);
        }
        st.lastTick = now;

        // В TaCZ пуля стартует на 0,1 блока ниже уровня глаз стрелка.
        Vec3 from = new Vec3(mob.getX(), mob.getEyeY() - 0.1, mob.getZ());
        Vec3 aim = pickVisiblePoint(mob, from, target, st.zone);
        if (aim == null) return null;

        double dx = aim.x - from.x;
        double dy = aim.y - from.y;
        double dz = aim.z - from.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float) (-(Mth.atan2(dy, horiz) * (180.0 / Math.PI)));
        return new float[]{pitch, yaw};
    }

    private static int pickZone(Mob mob) {
        int w0 = Math.max(0, FixesConfig.TACZ_NPC_AIM_HEAD.get());
        int w1 = Math.max(0, FixesConfig.TACZ_NPC_AIM_CHEST.get());
        int w2 = Math.max(0, FixesConfig.TACZ_NPC_AIM_ABDOMEN.get());
        int w3 = Math.max(0, FixesConfig.TACZ_NPC_AIM_LEGS.get());
        int total = w0 + w1 + w2 + w3;
        if (total <= 0) return 1;
        int r = mob.getRandom().nextInt(total);
        if (r < w0) return 0;
        r -= w0;
        if (r < w1) return 1;
        r -= w1;
        return r < w2 ? 2 : 3;
    }

    @Nullable
    private static Vec3 pickVisiblePoint(Mob mob, Vec3 from, LivingEntity target, int preferred) {
        Vec3 pref = pointAt(target, preferred);
        if (isClear(mob, from, pref)) return pref;
        // Ищем ближайшую по высоте открытую точку на теле.
        int bestZone = -1;
        int bestDist = Integer.MAX_VALUE;
        Vec3 bestVec = null;
        for (int z = 0; z < HEIGHT_SHARES.length; z++) {
            if (z == preferred) continue;
            int dist = Math.abs(z - preferred);
            if (dist >= bestDist) continue;
            Vec3 p = pointAt(target, z);
            if (isClear(mob, from, p)) {
                bestDist = dist;
                bestZone = z;
                bestVec = p;
            }
        }
        return bestZone >= 0 ? bestVec : null;
    }

    private static Vec3 pointAt(LivingEntity target, int zone) {
        double h = Math.max(0.2, target.getBbHeight());
        return new Vec3(target.getX(), target.getY() + h * HEIGHT_SHARES[zone], target.getZ());
    }

    private static boolean isClear(Mob mob, Vec3 from, Vec3 to) {
        BlockHitResult hit = mob.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
        return hit.getType() == HitResult.Type.MISS;
    }
}

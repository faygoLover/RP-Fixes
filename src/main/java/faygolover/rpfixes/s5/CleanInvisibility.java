package faygolover.rpfixes.s5;

import faygolover.rpfixes.FixesConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;

import javax.annotation.Nullable;

/**
 * Чистая замена {@code Better Invisibility} для ГМов и невидимых существ.
 * <ul>
 *     <li>Сервер: мобы не выбирают невидимого игрока целью ({@link LivingChangeTargetEvent}), а при наложении эффекта
 *         невидимости ближайшие мобы один раз сбрасывают его как цель — без сканирования каждый тик, без снятия
 *         эффекта при приближении или атаке и без переписывания длительности.</li>
 *     <li>Клиент: от обычных игроков полностью скрыты модель, броня, предметы в руках, Curios, тень, ник и частицы;
 *         другие ГМы ({@code op 2} / креатив / наблюдатель) и сам игрок в F5 видят невидимого игрока полупрозрачным
 *         (через {@code EntityInvisibilityMixin}).</li>
 * </ul>
 */
public final class CleanInvisibility {
    private CleanInvisibility() {}

    private static final double AGGRO_CLEAR_RADIUS = 48.0;

    /** Сервер: мобы не агрятся на невидимого игрока. */
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!FixesConfig.CLEAN_INVISIBILITY.get()) return;
        if (event.getNewTarget() instanceof Player player && player.isInvisible()) {
            event.setCanceled(true);
        }
    }

    /** Сервер: при получении невидимости разово сбросить цель у ближайших мобов, которые уже гнались за игроком. */
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (!FixesConfig.CLEAN_INVISIBILITY.get()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MobEffectInstance inst = event.getEffectInstance();
        if (inst == null || inst.getEffect() != MobEffects.INVISIBILITY) return;
        AABB box = player.getBoundingBox().inflate(AGGRO_CLEAR_RADIUS);
        for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, box)) {
            if (mob.getTarget() == player) {
                mob.setTarget(null);
            }
            if (mob.getLastHurtByMob() == player) {
                mob.setLastHurtByMob(null);
            }
        }
    }

    /** Клиентская часть: полное скрытие от игроков и полупрозрачность для ГМов. */
    public static final class Client {
        private Client() {}

        /** Может ли {@code viewer} видеть невидимого игрока {@code target} полупрозрачным (сам себя в F5 или другой ГМ). */
        public static boolean canSeeInvisiblePlayer(@Nullable Player viewer, Player target) {
            if (viewer == null) return false;
            return viewer == target || viewer.hasPermissions(2) || viewer.isCreative() || viewer.isSpectator();
        }

        private static boolean isGmViewer(@Nullable Player viewer) {
            return viewer != null && (viewer.hasPermissions(2) || viewer.isCreative() || viewer.isSpectator());
        }

        /** Отменяет рендер невидимого игрока (вместе с бронёй, оружием, Curios и ником) для обычных игроков. */
        public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
            if (!S5VisualRules.cleanInvisibility()) return;
            LivingEntity entity = event.getEntity();
            if (!entity.isInvisible()) return;
            Player viewer = Minecraft.getInstance().player;
            if (entity instanceof Player target) {
                if (!canSeeInvisiblePlayer(viewer, target)) {
                    event.setCanceled(true);
                }
            } else if (S5VisualRules.cleanInvisibilityHideMobEquipment() && !isGmViewer(viewer)) {
                event.setCanceled(true);
            }
        }
    }
}

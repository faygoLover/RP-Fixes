package faygolover.rpfixes.s5;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.event.common.GunDrawEvent;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.resource.pojo.data.gun.GunHeatData;
import com.tacz.guns.resource.pojo.data.gun.GunRecoilKeyFrame;
import faygolover.rpfixes.FixesConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;

/**
 * TaCZ, клиент: Погибель (S5 Guns, {@code s5guns:bane}) и другие ружья из {@code tacz_bane_guns}. Проверено на TaCZ 1.2.0.
 *
 * <p><b>Разгон.</b> Точность растёт за счёт «нагрева» самого ружья (данные пака: {@code heat.min_inaccuracy} &gt; 1,
 * свой Lua-скрипт держит нагрев, пока стреляют, и обнуляет его после паузы {@code heat.cooling_delay}). Здесь — отдача:
 * к обычной отдаче TaCZ добавляется толчок, который у первого выстрела в {@code tacz_bane_recoil_start} раз сильнее
 * обычной отдачи и линейно сходит на нет к выстрелу номер {@code heat.max / heat.per_shot}. Дальше остаётся обычная
 * отдача, пока очередь не прервётся на {@code heat.cooling_delay} мс (спуск отпущен) — тогда счёт с начала.
 *
 * <p><b>Голос.</b> Только для того, кто держит: свой выстрел продлевает ор, своя перезарядка и смена оружия — разовые
 * фразы. Чужие игроки голоса не слышат, им — обычные звуки ружья TaCZ (события от чужих здесь пропускаются).
 * См. {@link BaneYell}.
 *
 * <p>Классы TaCZ и клиента — только здесь; подписки ставит {@code RpFixes} на клиенте при загруженном {@code tacz}.
 */
public final class TaczBane {
    private TaczBane() {}

    /** Сколько мс без выстрелов считается «спуск отпущен», если у ружья нет данных нагрева. */
    private static final long DEFAULT_RESET_MS = 250;
    /** За сколько мс толчок отдачи доходит до камеры (плавно, а не рывком за кадр). */
    private static final float KICK_MS = 45f;

    private static long lastShotMs = -1;
    private static int streak;
    private static float pendingPitch;
    private static float pendingYaw;
    private static long lastFrameNs = -1;

    static boolean isBane(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IGun gun)) return false;
        ResourceLocation id = gun.getGunId(stack);
        return id != null && FixesConfig.TACZ_BANE_GUNS.get().contains(id.toString());
    }

    /** Клиент, LOW (после отдачи самого TaCZ): толчок отдачи и ор — только своего выстрела. */
    public static void onFire(GunFireEvent e) {
        if (e.getLogicalSide().isServer()) return;
        ItemStack stack = e.getGunItemStack();
        if (!isBane(stack)) return;
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null || e.getShooter() != me) return;
        if (FixesConfig.TACZ_BANE_YELL.get()) BaneYell.fire(me);
        ResourceLocation gunId = ((IGun) stack.getItem()).getGunId(stack);
        GunData data = TimelessAPI.getClientGunIndex(gunId).map(i -> i.getGunData()).orElse(null);
        if (data == null) return;

        long now = System.currentTimeMillis();
        int toNormal = 30;
        long resetMs = DEFAULT_RESET_MS;
        if (data.hasHeatData()) {
            GunHeatData heat = data.getHeatData();
            if (heat.getHeatPerShot() > 0) toNormal = Math.max(1, Math.round(heat.getHeatMax() / heat.getHeatPerShot()));
            resetMs = Math.max(50, heat.getCoolingDelay());
        }
        if (lastShotMs < 0 || now - lastShotMs > resetMs) streak = 0;
        lastShotMs = now;
        streak++;

        float extra = (float) (FixesConfig.TACZ_BANE_RECOIL_START.get() - 1.0) * Math.max(0f, 1f - (streak - 1) / (float) toNormal);
        if (extra <= 0f) return;
        float basePitch = firstFrame(data.getRecoil() == null ? null : data.getRecoil().getPitch(), 0.45f);
        float baseYaw = firstFrame(data.getRecoil() == null ? null : data.getRecoil().getYaw(), 0.275f);
        pendingPitch += basePitch * extra;
        pendingYaw += baseYaw * extra * 1.5f * (me.getRandom().nextFloat() * 2f - 1f);
    }

    /** Клиент, LOWEST: фраза своей перезарядки (отменённая перезарядка — без фразы). */
    public static void onReload(GunReloadEvent e) {
        if (e.getLogicalSide().isServer() || e.isCanceled() || !isMe(e.getEntity())) return;
        if (FixesConfig.TACZ_BANE_YELL.get() && isBane(e.getGunItemStack())) BaneYell.say(e.getEntity(), BaneYell.RELOAD);
    }

    /** Клиент: смена предмета в руке — фраза «убрал» или «достал». */
    public static void onDraw(GunDrawEvent e) {
        if (e.getLogicalSide().isServer() || !FixesConfig.TACZ_BANE_YELL.get() || !isMe(e.getEntity())) return;
        boolean was = isBane(e.getPreviousGunItem()), now = isBane(e.getCurrentGunItem());
        if (was && !now) BaneYell.say(e.getEntity(), BaneYell.UNEQUIP);
        else if (now && !was) BaneYell.say(e.getEntity(), BaneYell.DRAW);
    }

    private static boolean isMe(LivingEntity e) {
        return e != null && e == Minecraft.getInstance().player;
    }

    /** Наибольшее по модулю значение первого ключа отдачи (градусы). */
    private static float firstFrame(GunRecoilKeyFrame[] frames, float fallback) {
        if (frames == null || frames.length == 0 || frames[0].getValue() == null) return fallback;
        float m = 0f;
        for (float v : frames[0].getValue()) m = Math.max(m, Math.abs(v));
        return m > 0f ? m : fallback;
    }

    /** Каждый кадр: довести накопленный толчок до камеры за ~KICK_MS. */
    public static void onCamera(ViewportEvent.ComputeCameraAngles e) {
        long nowNs = System.nanoTime();
        float dtMs = lastFrameNs < 0 ? 16f : Math.min(100f, (nowNs - lastFrameNs) / 1_000_000f);
        lastFrameNs = nowNs;
        if (pendingPitch == 0f && pendingYaw == 0f) return;
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null) {
            pendingPitch = pendingYaw = 0f;
            return;
        }
        float part = Math.min(1f, dtMs / KICK_MS);
        float dp = pendingPitch * part;
        float dy = pendingYaw * part;
        pendingPitch -= dp;
        pendingYaw -= dy;
        if (Math.abs(pendingPitch) < 1e-3f) pendingPitch = 0f;
        if (Math.abs(pendingYaw) < 1e-3f) pendingYaw = 0f;
        me.setXRot(Mth.clamp(me.getXRot() - dp, -90f, 90f));
        me.setYRot(me.getYRot() - dy);
    }

    /** Клиент, конец тика: громкость и сторона ора по положению стрелков. */
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END) BaneYell.tick();
    }

    /** Выход из мира: замолчать. */
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        BaneYell.stopAll();
        pendingPitch = pendingYaw = 0f;
        streak = 0;
        lastShotMs = -1;
    }
}

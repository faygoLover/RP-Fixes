package faygolover.rpfixes.s5;

import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.network.message.ServerMessageSound;
import com.tacz.guns.sound.SoundManager;
import faygolover.rpfixes.FixesConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;

/**
 * TaCZ: осечка и «один заряд» для ружей из списков конфига (пневматика пака S5 Guns). У TaCZ своей осечки нет.
 * Классы TaCZ — только здесь; подписки ставит {@code RpFixes} при загруженном {@code tacz}. Проверено на TaCZ 1.1.8.
 *
 * <p><b>Осечка</b> ({@code tacz_misfire_guns}). Исход следующего выстрела бросается заранее, на сервере, когда ружьё
 * начинают заряжать, и лежит в NBT ружья ({@value #TAG}). Предмет доходит до клиента задолго до выстрела, поэтому:
 * <ul>
 *   <li>клиент при отмеченном ружье гасит свой {@code GunFireEvent}: без анимации, звука и отдачи выстрела;</li>
 *   <li>сервер отменяет {@code GunShootEvent}: пули нет, другие ничего не слышат, кроме звука {@code jam}
 *       (ключ {@code jam} в {@code sounds} дисплея ружья);</li>
 *   <li>шарик остаётся: из ствола он уходит обратно в магазин, и ружьё надо взвести ещё раз (взвод TaCZ для
 *       {@code manual_action}: следующее нажатие на спуск запускает анимацию и звук {@code bolt});</li>
 *   <li>после осечки исход бросается снова — следующая попытка тоже может не выйти.</li>
 * </ul>
 * Ружьё, заряженное не через перезарядку (выдано ГМом с шариком), стреляет без осечки, пока его не перезарядят.
 *
 * <p><b>Один заряд</b> ({@code tacz_single_load_guns}). У TaCZ ружьё с затвором {@code manual_action} держит шарик в
 * стволе плюс {@code ammo_amount} в магазине; переломка так не умеет. Пока ствол заряжен, перезарядка отменяется
 * (на клиенте и на сервере, клиент берёт список из своего конфига, по умолчанию тот же).
 */
public final class TaczMisfire {
    private TaczMisfire() {}

    /** NBT ружья: true — следующий выстрел будет осечкой. */
    public static final String TAG = "RpfMisfire";
    /** Сколько блоков слышно осечку другим. */
    private static final int JAM_DISTANCE = 16;

    private static boolean in(List<? extends String> list, ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IGun gun)) return false;
        ResourceLocation id = gun.getGunId(stack);
        return id != null && list.contains(id.toString());
    }

    private static boolean misfireGun(ItemStack stack) {
        return FixesConfig.TACZ_MISFIRE.get() && in(FixesConfig.TACZ_MISFIRE_GUNS.get(), stack);
    }

    private static boolean marked(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG);
    }

    private static void roll(ItemStack stack, LivingEntity shooter) {
        boolean jam = shooter.getRandom().nextDouble() < FixesConfig.TACZ_MISFIRE_CHANCE.get();
        if (jam) stack.getOrCreateTag().putBoolean(TAG, true);
        else if (stack.getTag() != null) stack.getTag().remove(TAG);
    }

    /** Обе стороны, LOWEST: второй шарик не досылать; на сервере — бросок на осечку для нового заряда. */
    public static void onReload(GunReloadEvent e) {
        ItemStack stack = e.getGunItemStack();
        if (!(stack.getItem() instanceof IGun gun)) return;
        if (in(FixesConfig.TACZ_SINGLE_LOAD_GUNS.get(), stack) && gun.hasBulletInBarrel(stack)) {
            e.setCanceled(true);
            return;
        }
        if (e.getLogicalSide().isServer() && misfireGun(stack)) roll(stack, e.getEntity());
    }

    /** Сервер: отмеченный выстрел — осечка. */
    public static void onShoot(GunShootEvent e) {
        if (!e.getLogicalSide().isServer()) return;
        ItemStack stack = e.getGunItemStack();
        if (!misfireGun(stack) || !marked(stack)) return;
        e.setCanceled(true);
        IGun gun = (IGun) stack.getItem();
        LivingEntity shooter = e.getShooter();
        if (gun.hasBulletInBarrel(stack)) {
            gun.setBulletInBarrel(stack, false);
            gun.setCurrentAmmoCount(stack, gun.getCurrentAmmoCount(stack) + 1);
        }
        roll(stack, shooter);
        ResourceLocation gunId = gun.getGunId(stack);
        ResourceLocation displayId = gun.getGunDisplayId(stack);
        SoundManager.sendSoundToNearby(shooter, JAM_DISTANCE, gunId, displayId, "jam", 1.0f, 1.0f);
        if (shooter instanceof ServerPlayer sp) {
            NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new ServerMessageSound(sp.getId(), gunId, displayId, "jam", 1.0f, 1.0f, JAM_DISTANCE));
        }
    }

    /** Клиент, HIGHEST: свой выстрел из отмеченного ружья не показывать (сервер его отменит). */
    public static void onFire(GunFireEvent e) {
        if (e.getLogicalSide().isServer()) return;
        ItemStack stack = e.getGunItemStack();
        if (misfireGun(stack) && marked(stack)) e.setCanceled(true);
    }
}

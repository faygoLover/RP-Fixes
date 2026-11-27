package faygolover.rpfixes.mixin.breaching;

import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.item.IGun;
import faygolover.rpfixes.FixesConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * TaCZ Tactical Breaching 1.0.5: гильза вылетает из любого ружья TaCZ. Если для патрона гильза не настроена, мод
 * рисует запасной предмет — золотой самородок. Ружьям из {@code tacz_no_casing_guns} (пневматика S5 Guns) гильза не
 * положена: здесь она просто не появляется. Дымок у дула остаётся как был.
 * Цель есть только в собранной сборке (имена SRG), поэтому {@code remap = false}.
 */
@Mixin(targets = "com.victoriomods.taczballisticbreaching.ShellCasingSpawner", remap = false)
public abstract class NoCasingMixin {

    @Redirect(method = "onGunFire", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;m_7967_(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean rpfixes$noCasing(ServerLevel level, Entity casing, GunFireEvent event) {
        if (noCasing(event.getGunItemStack())) return false;
        return level.addFreshEntity(casing);
    }

    private static boolean noCasing(ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null) return false;
        ResourceLocation id = gun.getGunId(stack);
        if (id == null) return false;
        try {
            return FixesConfig.TACZ_NO_CASING_GUNS.get().contains(id.toString());
        } catch (IllegalStateException notLoadedYet) {
            return false;
        }
    }
}

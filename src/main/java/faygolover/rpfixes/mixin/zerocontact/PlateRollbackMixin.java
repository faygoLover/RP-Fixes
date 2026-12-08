package faygolover.rpfixes.mixin.zerocontact;

import faygolover.rpfixes.fix.ZeroContactPlateRollback;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * ZeroContact: безопасный возврат бронеплиты/маски при снятии плитника/шлема без дюпа при полном инвентаре.
 * См. {@link ZeroContactPlateRollback}.
 */
@Mixin(targets = "net.zerocontact.events.ArmorUnEquippedHelper", remap = false)
public abstract class PlateRollbackMixin {
    @Inject(method = "rollBackItem", at = @At("HEAD"), cancellable = true, require = 0)
    private static void rpfixes$safeRollBack(ItemStack stack, Player player, CallbackInfo ci) {
        if (ZeroContactPlateRollback.rollBack(stack, player)) ci.cancel();
    }
}

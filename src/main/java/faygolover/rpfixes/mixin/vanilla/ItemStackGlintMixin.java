package faygolover.rpfixes.mixin.vanilla;

import faygolover.rpfixes.s5.S5VisualRules;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Правила S5, клиент: скрыть перелив зачарований (заменяет ресурспак No Enchant Glint). */
@Mixin(ItemStack.class)
public abstract class ItemStackGlintMixin {
    @Inject(method = "hasFoil", at = @At("HEAD"), cancellable = true)
    private void rpfixes$hideGlint(CallbackInfoReturnable<Boolean> cir) {
        if (S5VisualRules.hideEnchantGlint()) {
            cir.setReturnValue(false);
        }
    }
}

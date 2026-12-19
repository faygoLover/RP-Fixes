package faygolover.rpfixes.mixin.emf;

import faygolover.rpfixes.fix.FaPlayerOffhand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "traben.entity_model_features.models.animation.math.methods.emf.NBTMethod", remap = false)
public abstract class OffhandMixin {
    @Inject(method = "nbtMethodStatic(Ljava/lang/String;Ljava/lang/String;)Z", at = @At("HEAD"),
            cancellable = true, require = 0)
    private static void rpfixes$checkHand(String path, String test, CallbackInfoReturnable<Boolean> result) {
        Boolean match = FaPlayerOffhand.check(path, test);
        if (match != null) result.setReturnValue(match);
    }
}

package faygolover.rpfixes.mixin.cybernetic;

import faygolover.rpfixes.fix.GeoHandsSkip;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Не копировать обе руки каждый тик, если в руках нет GeoItem. См. {@link GeoHandsSkip}. */
@Pseudo
@Mixin(targets = "net.mcreator.techdecor.init.ItemAnimationFactory", remap = false)
public abstract class CyberneticHandAnimCopyMixin {
    @Inject(method = "animatedItems", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void rpfixes$skipCopy(TickEvent.PlayerTickEvent event, CallbackInfo ci) {
        if (GeoHandsSkip.skip(event)) ci.cancel();
    }
}

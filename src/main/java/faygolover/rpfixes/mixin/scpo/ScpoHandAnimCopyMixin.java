package faygolover.rpfixes.mixin.scpo;

import faygolover.rpfixes.fix.GeoHandsSkip;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Не копировать обе руки каждый тик, если в руках нет GeoItem. См. {@link GeoHandsSkip}. */
@Pseudo
@Mixin(targets = "net.scpo.init.ItemAnimationFactory", remap = false)
public abstract class ScpoHandAnimCopyMixin {
    @Inject(method = "animatedItems", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void rpfixes$skipCopy(TickEvent.PlayerTickEvent event, CallbackInfo ci) {
        if (GeoHandsSkip.skip(event)) ci.cancel();
    }
}

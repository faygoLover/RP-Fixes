package faygolover.rpfixes.mixin.tacznpcs;

import com.tacz.guns.api.entity.ShootResult;
import faygolover.rpfixes.s5.TaczNpcAim;
import mod.cdv.tnpc.entity.AutoGunOperator;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Supplier;

/** Подмена углов выстрела стрелка TacZ: NPCs (2.1.0) на выбранную зону тела цели. */
@Mixin(value = AutoGunOperator.class, remap = false)
public abstract class AutoGunOperatorAimMixin {
    @Shadow
    public abstract ShootResult shoot(Supplier<Float> pitch, Supplier<Float> yaw, long timestamp);

    @Unique
    private boolean rpfixes$aimRedirecting;

    @Inject(method = "shoot(Ljava/util/function/Supplier;Ljava/util/function/Supplier;J)Lcom/tacz/guns/api/entity/ShootResult;",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void rpfixes$redirectBodyAim(Supplier<Float> pitch, Supplier<Float> yaw, long timestamp,
                                         CallbackInfoReturnable<ShootResult> cir) {
        if (rpfixes$aimRedirecting) return;
        float[] angles = TaczNpcAim.aimAngles((Mob) (Object) this);
        if (angles == null) return;
        rpfixes$aimRedirecting = true;
        try {
            cir.setReturnValue(this.shoot(() -> angles[0], () -> angles[1], timestamp));
        } finally {
            rpfixes$aimRedirecting = false;
        }
    }
}

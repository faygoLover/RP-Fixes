package faygolover.rpfixes.mixin.exposure;

import faygolover.rpfixes.FixesConfig;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Exposure 1.9.21, сервер: штатив камеры шлёт свой поворот всем игрокам сервера раз в 10 тиков (а с оператором —
 * каждый тик), даже если не поворачивался: ~4 пакета/с на штатив на игрока, 53–84/с на живом. Первичный поворот
 * новый наблюдатель получает при появлении сущности (addPairing). Шлём только когда поворот изменился.
 */
@Pseudo
@Mixin(targets = "io.github.mortuusars.exposure.world.entity.CameraStandEntity", remap = false)
public abstract class CameraStandRotationMixin {
    @Shadow public abstract void syncRotationToClients();

    @Unique private float rpfixes$sentY = Float.NaN;
    @Unique private float rpfixes$sentX = Float.NaN;

    @Inject(method = "syncRotationToClientsIfNeeded", at = @At("HEAD"), cancellable = true, require = 0)
    private void rpfixes$onlyOnChange(CallbackInfo ci) {
        boolean on;
        try { on = FixesConfig.EXPOSURE_STAND_ROTATION_ON_CHANGE.get(); } catch (IllegalStateException notLoaded) { on = true; }
        if (!on) return;
        Entity self = (Entity) (Object) this;
        if (self.level().isClientSide) return;
        float y = self.getYRot(), x = self.getXRot();
        if (y == rpfixes$sentY && x == rpfixes$sentX) { ci.cancel(); return; }
        rpfixes$sentY = y;
        rpfixes$sentX = x;
        syncRotationToClients();
        ci.cancel();
    }
}

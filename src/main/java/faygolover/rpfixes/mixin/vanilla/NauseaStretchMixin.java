package faygolover.rpfixes.mixin.vanilla;

import faygolover.rpfixes.FixesConfig;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Ванилла, тошнота (Nausea): растяжение экрана слишком сильное (просьба Алекса 03.12). Оставляем долю
 * {@code nausea_stretch} (по умолчанию 0.3) от растяжения; вращение без растяжения взаимно гасится, так что слабее становится весь эффект. Только клиент.
 */
@Mixin(GameRenderer.class)
public abstract class NauseaStretchMixin {
    @ModifyArg(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"), index = 0)
    private float rpfixes$softStretch(float x) {
        float keep;
        try { keep = FixesConfig.NAUSEA_STRETCH.get().floatValue(); } catch (IllegalStateException notLoaded) { keep = 0.3F; }
        return 1.0F + (x - 1.0F) * keep;
    }
}

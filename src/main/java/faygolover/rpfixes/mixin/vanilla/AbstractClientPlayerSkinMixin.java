package faygolover.rpfixes.mixin.vanilla;

import faygolover.rpfixes.s5.S5LiveSkins;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Подменяет текстуру и модель скина игрока на лету при получении S5SkinUpdate без перезахода на сервер.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerSkinMixin {

    @Inject(method = "isSkinLoaded", at = @At("HEAD"), cancellable = true)
    private void rpfixes$isSkinLoaded(CallbackInfoReturnable<Boolean> cir) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        if (S5LiveSkins.Client.get(self.getUUID()) != null) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getSkinTextureLocation", at = @At("HEAD"), cancellable = true)
    private void rpfixes$getSkinTextureLocation(CallbackInfoReturnable<ResourceLocation> cir) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        S5LiveSkins.Client.LiveSkin live = S5LiveSkins.Client.get(self.getUUID());
        if (live != null) {
            cir.setReturnValue(live.location());
        }
    }

    @Inject(method = "getModelName", at = @At("HEAD"), cancellable = true)
    private void rpfixes$getModelName(CallbackInfoReturnable<String> cir) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        S5LiveSkins.Client.LiveSkin live = S5LiveSkins.Client.get(self.getUUID());
        if (live != null) {
            cir.setReturnValue(live.model());
        }
    }
}

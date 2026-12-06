package faygolover.rpfixes.mixin.zerocontact;

import faygolover.rpfixes.fix.ZeroContactSync;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * ZeroContact: PlayerStamina.staminaTick шлёт игроку выносливость каждый тик — и когда его выносливость выключена
 * (staminaState = false, у нас своя RP Stamina). Пакет уходит, только если значение или «вкл/выкл» изменились.
 * Пакет SyncStaminaPacket читается в {@link ZeroContactSync} по имени класса: в build-79 он переехал в network.s2c.
 */
@Mixin(targets = "net.zerocontact.network.ModMessages", remap = false)
public abstract class StaminaSyncMixin {
    @Inject(method = "sendToPlayer", at = @At("HEAD"), cancellable = true, require = 0)
    private static void rpfixes$onlyChanged(Object msg, ServerPlayer player, CallbackInfo ci) {
        if (!ZeroContactSync.shouldSend(msg, player)) ci.cancel();
    }
}

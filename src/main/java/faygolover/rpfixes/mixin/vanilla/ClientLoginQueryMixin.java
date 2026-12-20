package faygolover.rpfixes.mixin.vanilla;

import faygolover.rpfixes.s5.S5LoginGate;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.login.ClientboundCustomQueryPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Вход S5, клиент ({@link S5LoginGate.Client}): ответить серверу токеном или сохранить новый — до Forge и ванили. */
@Mixin(ClientHandshakePacketListenerImpl.class)
public abstract class ClientLoginQueryMixin {
    @Shadow @Final private Connection connection;

    @Inject(method = "handleCustomQuery", at = @At("HEAD"), cancellable = true)
    private void rpfixes$s5Query(ClientboundCustomQueryPacket packet, CallbackInfo ci) {
        if (S5LoginGate.Client.onQuery(connection, packet)) ci.cancel();
    }
}

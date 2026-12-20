package faygolover.rpfixes.mixin.vanilla;

import com.mojang.authlib.GameProfile;
import faygolover.rpfixes.s5.S5LoginGate;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.login.ServerboundCustomQueryPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Вход S5 ({@link S5LoginGate}): игрок попадает в мир только после проверки токена панелью. Пока ждём, {@code tick}
 * в состоянии READY_TO_ACCEPT каждый тик зовёт {@code handleAcceptedLogin}, а мы его отменяем; общий таймаут входа
 * ванили (600 тиков) остаётся страховкой.
 */
@Mixin(ServerLoginPacketListenerImpl.class)
public abstract class ServerLoginGateMixin {
    @Shadow @Final Connection connection;
    @Shadow @Final MinecraftServer server;
    @Shadow public GameProfile gameProfile;
    @Shadow public abstract void disconnect(Component reason);

    @Unique private final S5LoginGate.State rpfixes$s5 = new S5LoginGate.State();

    @Inject(method = "handleAcceptedLogin", at = @At("HEAD"), cancellable = true)
    private void rpfixes$s5Gate(CallbackInfo ci) {
        if (S5LoginGate.hold(rpfixes$s5, connection, server, gameProfile, this::disconnect)) ci.cancel();
    }

    @Inject(method = "handleCustomQueryPacket", at = @At("HEAD"), cancellable = true)
    private void rpfixes$s5Reply(ServerboundCustomQueryPacket packet, CallbackInfo ci) {
        if (S5LoginGate.onReply(rpfixes$s5, packet)) ci.cancel();
    }
}

package faygolover.rpfixes.mixin.decocraft;

import faygolover.rpfixes.FixesConfig;
import faygolover.rpfixes.fix.DecocraftAnimations;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Objects;

/** Не запускаем бесконечный idle → idle и ограничиваем рассылку настоящих переходов. */
@Pseudo
@Mixin(targets = "com.razz.decocraft.common.tileentities.AnimatedTileEntity", remap = false)
public abstract class AnimatedTileEntityMixin {
    @Shadow private String animationName;
    @Unique private String rpfixes$previousAnimation;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private static void rpfixes$skipIdle(Level level, BlockPos pos, BlockState state, BlockEntity tile, CallbackInfo ci) {
        if (level instanceof ServerLevel && FixesConfig.DECOCRAFT_ANIMATION_SYNC.get()
                && DecocraftAnimations.stationary(((AnimatedTileEntityMixin) (Object) tile).animationName)) {
            ci.cancel();
        }
    }

    @Inject(method = "setAnimationName", at = @At("HEAD"), require = 0)
    private void rpfixes$remember(String requested, CallbackInfo ci) {
        rpfixes$previousAnimation = animationName;
    }

    // К моменту send мод уже разрешил any/any_other и записал фактическое имя.
    @Redirect(method = "setAnimationName", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/network/simple/SimpleChannel;send(Lnet/minecraftforge/network/PacketDistributor$PacketTarget;Ljava/lang/Object;)V"))
    private void rpfixes$sendChange(SimpleChannel channel, PacketDistributor.PacketTarget original, Object message) {
        if (!FixesConfig.DECOCRAFT_ANIMATION_SYNC.get()) {
            channel.send(original, message);
        } else if (!Objects.equals(rpfixes$previousAnimation, animationName)) {
            DecocraftAnimations.send((BlockEntity) (Object) this, channel, message);
        }
    }
}

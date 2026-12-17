package faygolover.rpfixes.mixin.vanilla;

import faygolover.rpfixes.s5.CleanInvisibility;
import faygolover.rpfixes.s5.S5VisualRules;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Правила S5, клиент: другие ГМы и сам игрок в F5 видят невидимого игрока полупрозрачным. */
@Mixin(Entity.class)
public abstract class EntityInvisibilityMixin {
    @Inject(method = "isInvisibleTo", at = @At("HEAD"), cancellable = true)
    private void rpfixes$gmSeesInvisible(Player viewer, CallbackInfoReturnable<Boolean> cir) {
        if (S5VisualRules.cleanInvisibility()
                && (Object) this instanceof Player target
                && target.isInvisible()
                && CleanInvisibility.Client.canSeeInvisiblePlayer(viewer, target)) {
            cir.setReturnValue(false);
        }
    }
}

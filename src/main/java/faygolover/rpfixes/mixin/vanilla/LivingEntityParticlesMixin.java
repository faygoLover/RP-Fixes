package faygolover.rpfixes.mixin.vanilla;

import faygolover.rpfixes.s5.S5VisualRules;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Правила S5, клиент: скрыть частицы эффектов зелий вокруг существ (заменяет RemovePotionParticles) и у невидимых. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityParticlesMixin {
    @Redirect(
            method = "tickEffects",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"
            )
    )
    private void rpfixes$suppressEffectParticles(Level level, ParticleOptions particle, double x, double y, double z, double xd, double yd, double zd) {
        if (S5VisualRules.hidePotionParticles()) return;
        if (S5VisualRules.cleanInvisibility() && ((LivingEntity) (Object) this).isInvisible()) return;
        level.addParticle(particle, x, y, z, xd, yd, zd);
    }
}

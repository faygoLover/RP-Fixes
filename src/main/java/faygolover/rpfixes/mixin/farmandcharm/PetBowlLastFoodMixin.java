package faygolover.rpfixes.mixin.farmandcharm;

import faygolover.rpfixes.FixesConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.satisfy.farm_and_charm.core.block.PetBowlBlock;
import net.satisfy.farm_and_charm.core.block.entity.PetBowlBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * farm_and_charm 1.0.14, PetBowlBlock.use: мод сперва забирает корм из руки, а потом кладёт в миску «предмет из руки».
 * Если порция была последней, рука уже пуста: в миску ложился воздух, и корм пропадал. Теперь корм забираем после того,
 * как миска его получила. Второй shrink в методе — корм (первый — бирка).
 */
@Mixin(value = PetBowlBlock.class, remap = false)
public abstract class PetBowlLastFoodMixin {
    @Redirect(method = "m_6227_", remap = false, require = 0, at = @At(value = "INVOKE", ordinal = 1, remap = true,
            target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private void rpfixes$keepForBowl(ItemStack held, int amount) {
        if (!FixesConfig.FARMCHARM_PET_BOWL_LAST_FOOD.get()) held.shrink(amount);
    }

    @Redirect(method = "m_6227_", remap = false, require = 0, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/satisfy/farm_and_charm/core/block/entity/PetBowlBlockEntity;onFed(Lnet/minecraft/world/item/ItemStack;)V"))
    private void rpfixes$takeAfterFed(PetBowlBlockEntity bowl, ItemStack held, BlockState state, Level level, BlockPos pos,
                                      Player player, InteractionHand hand, BlockHitResult hit) {
        bowl.onFed(held);
        if (FixesConfig.FARMCHARM_PET_BOWL_LAST_FOOD.get() && !player.getAbilities().instabuild) held.shrink(1);
    }
}

package faygolover.rpfixes.mixin.securitycraft;

import faygolover.rpfixes.FixesConfig;
import net.geforcemods.securitycraft.blockentities.ReinforcedChiseledBookshelfBlockEntity;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SecurityCraft: ReinforcedChiseledBookshelfBlockEntity.getUpdateTag() возвращал saveWithoutMetadata(),
 * отправляя в сетевом пакете чанка полные тексты всех книг (до 600 КБ на чанк при 24 полках).
 * Ванильная ChiseledBookShelfBlockEntity не шлёт Items клиенту — вид занятых слотов хранится в BlockState.
 * Оставляем owner/modules, вырезаем только Items из сетевого тега (saveAdditional на диск не трогаем).
 */
@Mixin(value = ReinforcedChiseledBookshelfBlockEntity.class, remap = false)
public abstract class BookshelfSyncMixin {
    @Inject(method = {"m_5995_", "getUpdateTag"}, at = @At("RETURN"))
    private void rpf$stripBooks(CallbackInfoReturnable<CompoundTag> cir) {
        if (!FixesConfig.SECURITYCRAFT_BOOKSHELF_STRIP_ITEMS.get()) return;
        CompoundTag tag = cir.getReturnValue();
        if (tag != null) tag.remove("Items");
    }
}

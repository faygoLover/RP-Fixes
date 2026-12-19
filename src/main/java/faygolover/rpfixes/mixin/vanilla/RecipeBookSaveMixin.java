package faygolover.rpfixes.mixin.vanilla;

import faygolover.rpfixes.FixesConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.stats.RecipeBook;
import net.minecraft.stats.ServerRecipeBook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Книга рецептов в файле игрока: у нас все ~18 тыс. рецептов открывает Quark при каждом входе, книга скрыта.
 * Ванилла пишет их дважды (recipes и toBeDisplayed, ~1,5 МБ NBT на игрока) при каждом автосохранении
 * в главном потоке — тик ~1 с раз в 5 мин при 14 игроках. Пишем только настройки книги и пустые списки.
 */
@Mixin(ServerRecipeBook.class)
public abstract class RecipeBookSaveMixin {
    @Inject(method = "toNbt", at = @At("HEAD"), cancellable = true)
    private void rpfixes$noRecipeList(CallbackInfoReturnable<CompoundTag> cir) {
        boolean on;
        try { on = FixesConfig.RECIPE_BOOK_NO_SAVE.get(); } catch (IllegalStateException notLoaded) { on = true; }
        if (!on) return;
        CompoundTag tag = new CompoundTag();
        ((RecipeBook) (Object) this).getBookSettings().write(tag);
        tag.put("recipes", new ListTag());
        tag.put("toBeDisplayed", new ListTag());
        cir.setReturnValue(tag);
    }
}

package faygolover.rpfixes.mixin.customnpcs;

import faygolover.rpfixes.FixesConfig;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Custom NPCs GBPort, клиент: NBT-книжка («Редактировать NBT») открывала редактор одной строкой {@code CompoundTag.toString()}.
 * В BetaZavr там был {@code NBTJsonUtil.Convert} — по ключу на строке, с отступами, подсветка читается. GBPort этот
 * форматтер сохранил, но не зовёт; зовём его сами. Сохранение не меняется: книжка, как и в BetaZavr, разбирает текст
 * обратно {@code TagParser}. Очень большой NBT (свыше 30000 знаков в виде дерева) — одной строкой, как в BetaZavr.
 */
@Pseudo
@Mixin(targets = "noppes.npcs.client.gui.GuiNbtBook", remap = false)
public abstract class NbtBookPrettyMixin {
    @Unique
    private static final int RPFIXES$MAX_PRETTY = 30000;
    @Unique
    private static MethodHandle rpfixes$convert;
    @Unique
    private static boolean rpfixes$looked;

    @Redirect(method = "buttonEvent", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/CompoundTag;toString()Ljava/lang/String;"), require = 0)
    private String rpfixes$prettyNbt(CompoundTag tag) {
        String flat = tag.toString();
        if (!FixesConfig.CNPC_PRETTY_NBT_BOOK.get()) return flat;
        MethodHandle convert = rpfixes$convert();
        if (convert == null) return flat;
        try {
            String pretty = (String) convert.invokeExact(tag);
            return pretty.length() > RPFIXES$MAX_PRETTY ? flat : pretty;
        } catch (Throwable e) {
            return flat;
        }
    }

    @Unique
    private static MethodHandle rpfixes$convert() {
        if (!rpfixes$looked) {
            rpfixes$looked = true;
            try {
                Class<?> util = Class.forName("noppes.npcs.util.NBTJsonUtil");
                rpfixes$convert = MethodHandles.publicLookup().findStatic(util, "Convert",
                        MethodType.methodType(String.class, CompoundTag.class));
            } catch (ReflectiveOperationException | LinkageError e) {
                rpfixes$convert = null;
            }
        }
        return rpfixes$convert;
    }
}

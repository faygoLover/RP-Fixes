package faygolover.rpfixes.fix;

import faygolover.rpfixes.FixesConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import software.bernie.geckolib.animatable.GeoItem;

/**
 * SCP: Overtime 2.1 и Cybernetic System 1.4.1, ItemAnimationFactory.animatedItems: на каждый тик игрока, в обеих фазах
 * и на обеих сторонах, мод сначала копирует предметы обеих рук (ItemStack.copy — копия всего NBT и capabilities) и только
 * потом смотрит, START ли это и есть ли в руках GeoItem. С книгой в руке — до 80 копий в секунду на игрока на сторону.
 * Выходим раньше, если мод всё равно ничего бы не сделал. С GeoItem в руке в фазе START обработчик работает как был.
 */
public final class GeoHandsSkip {
    private GeoHandsSkip() {}

    public static boolean skip(TickEvent.PlayerTickEvent event) {
        boolean on;
        try { on = FixesConfig.GEO_HANDS_SKIP.get(); } catch (IllegalStateException notLoaded) { on = true; }
        if (!on) return false;
        if (event.phase != TickEvent.Phase.START) return true;
        Player p = event.player;
        return !(p.getMainHandItem().getItem() instanceof GeoItem) && !(p.getOffhandItem().getItem() instanceof GeoItem);
    }
}

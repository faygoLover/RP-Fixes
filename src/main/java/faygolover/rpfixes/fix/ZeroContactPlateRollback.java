package faygolover.rpfixes.fix;

import faygolover.rpfixes.FixesConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * ZeroContact: при снятии разгрузки/плитника {@code ArmorUnEquippedHelper.rollBackItem} зовёт
 * {@code Inventory.placeItemBackInInventory(stack)} прямо на стеке из слота Curios. Когда свободных ячеек в
 * инвентаре нет, ванилла вызывает {@code player.drop(stack, false)}, не обнуляя {@code stack}: бронеплита
 * остаётся в слоте Curios и каждый тик выкидывает новую копию. Здесь сначала забираем копию и обнуляем исходный
 * стек, а уже потом возвращаем копию игроку.
 */
public final class ZeroContactPlateRollback {
    private ZeroContactPlateRollback() {}

    /** true — откат выполнен здесь, оригинальный метод пропускаем. */
    public static boolean rollBack(ItemStack stack, Player player) {
        if (!FixesConfig.ZEROCONTACT_PLATE_ROLLBACK.get()) return false;
        if (stack == null || stack.isEmpty() || player == null) return true;
        ItemStack copy = stack.copy();
        stack.setCount(0);
        player.getInventory().placeItemBackInInventory(copy);
        return true;
    }
}

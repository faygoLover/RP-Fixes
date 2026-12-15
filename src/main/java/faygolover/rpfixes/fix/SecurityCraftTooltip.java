package faygolover.rpfixes.fix;

import faygolover.rpfixes.FixesConfig;
import net.geforcemods.securitycraft.api.IReinforcedBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

import java.util.List;

/**
 * SecurityCraft, клиент: жирная красная надпись в подсказке всех укреплённых блоков (IReinforcedBlock),
 * чтобы ведущие использовали обычные блоки + FL Tint вместо создания тысяч BlockEntity.
 */
public final class SecurityCraftTooltip {
    private SecurityCraftTooltip() {}

    private static final Component LINE1 = Component.literal("⚠ ЖРЁТ РЕСУРСЫ СЕРВЕРА! (BlockEntity на каждый блок)")
            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
    private static final Component LINE2 = Component.literal("Используйте обычные блоки + FL Tint (валик / палка защиты)")
            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);

    public static void onTooltip(ItemTooltipEvent event) {
        if (!FixesConfig.SECURITYCRAFT_REINFORCED_WARNING.get()) return;
        if (!(event.getItemStack().getItem() instanceof BlockItem bi)) return;
        if (!(bi.getBlock() instanceof IReinforcedBlock)) return;
        List<Component> tip = event.getToolTip();
        int idx = tip.isEmpty() ? 0 : 1;
        tip.add(idx, LINE2);
        tip.add(idx, LINE1);
    }
}

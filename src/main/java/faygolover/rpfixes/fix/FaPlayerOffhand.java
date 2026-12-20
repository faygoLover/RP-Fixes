package faygolover.rpfixes.fix;

import faygolover.rpfixes.FixesConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;


/** FA+Player 1.1, a_player_variables.jpm. Слот -106 — вторая рука рисуемого игрока. */
public final class FaPlayerOffhand {
    private FaPlayerOffhand() {}

    // null оставляет исходную проверку EMF для любых других выражений и неизвестных состояний.
    public static Boolean check(String path, String test) {
        if (!"Inventory".equals(path.strip())) return null;
        String item = switch (test.strip()) {
            case "raw:iregex:.*Slot:-106b.*shield.*" -> "shield";
            case "raw:iregex:.*Slot:-106b.*filled_map.*" -> "filled_map";
            default -> null;
        };
        if (item == null || !FixesConfig.FA_PLAYER_OFFHAND.get()) return null;
        Player player = EmfPlayer.get();
        if (player == null) return null;
        var stack = player.getOffhandItem();
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().contains(item);
    }
}

package faygolover.rpfixes.fix;

import faygolover.rpfixes.FixesConfig;
import faygolover.rpfixes.RpFixes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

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
        Player player = Access.player();
        if (player == null) return null;
        var stack = player.getOffhandItem();
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().contains(item);
    }

    // Как в EmoteFixes, привязываемся к необязательному API один раз.
    private static final class Access {
        private static MethodHandle state, entity;
        static {
            try {
                var lookup = MethodHandles.publicLookup();
                String prefix = "traben.entity_model_features.models.animation.state.";
                Class<?> type = Class.forName(prefix + "EMFEntityRenderState");
                state = lookup.unreflect(Class.forName(prefix + "EMFState").getMethod("state"))
                        .asType(MethodType.methodType(Object.class));
                entity = lookup.unreflect(type.getMethod("emfEntity"))
                        .asType(MethodType.methodType(Object.class, Object.class));
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                disable(e);
            }
        }

        static Player player() {
            if (state == null) return null;
            try {
                Object current = state.invokeExact();
                if (current != null && entity.invokeExact(current) instanceof Player player) return player;
            } catch (Throwable e) {
                if (e instanceof Error error && !(error instanceof LinkageError)) throw error;
                disable(e);
            }
            return null;
        }

        private static void disable(Throwable e) {
            state = null;
            RpFixes.LOGGER.warn("FA+Player: оставляем стандартную проверку EMF", e);
        }
    }
}

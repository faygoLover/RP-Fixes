package faygolover.rpfixes.fix;

import faygolover.rpfixes.RpFixes;
import net.minecraft.world.entity.player.Player;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Игрок, которого EMF сейчас анимирует (EMFState.state().emfEntity()). Без жёсткой зависимости от EMF. */
public final class EmfPlayer {
    private EmfPlayer() {}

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

    public static Player get() {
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
        RpFixes.LOGGER.warn("RP Fixes: нет доступа к текущей сущности EMF", e);
    }
}

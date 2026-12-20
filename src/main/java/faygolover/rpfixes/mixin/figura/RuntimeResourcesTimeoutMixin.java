package faygolover.rpfixes.mixin.figura;

import faygolover.rpfixes.RpFixes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Защита от мёртвого зависания клиента при входе (JER/JEI -> ReloadableResourceManager.createReload ->
 * FiguraRuntimeResources.joinFuture): фоновое скачивание ассетов Figura читает HTTP-поток без таймаута, и
 * {@code future.join()} навсегда блокирует Render thread. Ограничиваем ожидание 1.5 с.
 */
@Mixin(targets = "org.figuramc.figura.resources.FiguraRuntimeResources", remap = false)
public abstract class RuntimeResourcesTimeoutMixin {
    @Shadow private static CompletableFuture<Void> future;
    @Unique private static boolean rpfixes$loggedTimeout;

    @Inject(method = "joinFuture", at = @At("HEAD"), cancellable = true)
    private static void rpfixes$boundedJoin(CallbackInfo ci) {
        CompletableFuture<Void> f = future;
        if (f != null && !f.isDone()) {
            try {
                f.get(1500L, TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                if (!rpfixes$loggedTimeout) {
                    rpfixes$loggedTimeout = true;
                    RpFixes.LOGGER.warn("RP Fixes: FiguraRuntimeResources.joinFuture() превысил 1.5 с — пропускаем, чтобы не вешать Render thread");
                }
            } catch (Exception e) {
                RpFixes.LOGGER.warn("RP Fixes: ошибка ожидания FiguraRuntimeResources: {}", e.getMessage());
            }
        }
        ci.cancel();
    }
}

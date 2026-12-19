package faygolover.rpfixes.mixin.tacz;

import faygolover.rpfixes.FixesConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.concurrent.CompletableFuture;

/**
 * TaCZ 1.2.0, клиент: при входе сервер присылает ганпак, ClientIndexManager.reload заново строит модели оружия
 * в одном фоновом потоке, а поток рендера ждёт их все (join). На слабых ПК игра висит 15–35 с, сервер видит
 * паузу связи. Не ждём: модели достраиваются в фоне, рендер при нужде подождёт одну модель
 * (так TaCZ уже делает для своих ленивых моделей, EnableLazyClientAssetLoad).
 */
@Pseudo
@Mixin(targets = "com.tacz.guns.client.resource.ClientIndexManager", remap = false)
public abstract class GunPackPreloadMixin {
    @Redirect(method = "preloadExternalModels", require = 0, at = @At(value = "INVOKE",
            target = "Ljava/util/concurrent/CompletableFuture;join()Ljava/lang/Object;"))
    private static Object rpfixes$noWait(CompletableFuture<?> all) {
        boolean on;
        try { on = FixesConfig.TACZ_NO_PRELOAD_WAIT.get(); } catch (IllegalStateException notLoaded) { on = true; }
        return on ? null : all.join();
    }
}

package faygolover.rpfixes.mixin.journeymap;

import faygolover.rpfixes.FixesConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.net.URL;

/** В JourneyMap 6.0.6 imageRequests используется только здесь. URL.hashCode может ждать DNS. */
@Pseudo
@Mixin(targets = "journeymap.client.texture.IgnSkin", remap = false)
public abstract class IgnSkinMixin {
    @ModifyArg(method = "getImageFromUrl", index = 0, require = 0, at = @At(value = "INVOKE",
            target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object rpfixes$lookup(Object key) {
        return rpfixes$skinKey(key);
    }

    // Обе ветки: новая загрузка и дополнительный получатель уже запрошенного изображения.
    @ModifyArg(method = "getImageFromUrl", index = 0, require = 0, at = @At(value = "INVOKE",
            target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object rpfixes$store(Object key) {
        return rpfixes$skinKey(key);
    }

    private static Object rpfixes$skinKey(Object key) {
        return key instanceof URL url && FixesConfig.JOURNEYMAP_SKIN_KEYS.get() ? url.toExternalForm() : key;
    }
}

package faygolover.rpfixes.mixin.figura;

import faygolover.rpfixes.fix.FiguraLoginClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.UUID;

/** Figura: запросы и подписки по offline UUID не отбрасываются, см. {@link FiguraLoginClient#uuidVersion}. */
@Pseudo
@Mixin(targets = "org.figuramc.figura.backend2.NetworkStuff", remap = false)
public abstract class NetworkStuffOfflineUuidMixin {
    @Redirect(method = "checkUUID", require = 0, at = @At(value = "INVOKE", target = "Ljava/util/UUID;version()I"))
    private static int rpfixes$offlineUuid(UUID id) {
        return FiguraLoginClient.uuidVersion(id);
    }
}

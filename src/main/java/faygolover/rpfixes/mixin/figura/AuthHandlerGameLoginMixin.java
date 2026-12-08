package faygolover.rpfixes.mixin.figura;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.exceptions.AuthenticationException;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import faygolover.rpfixes.fix.FiguraLoginClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Figura: вход без аккаунта Ely.by или Mojang — через игровой сервер, см. {@link FiguraLoginClient}. */
@Pseudo
@Mixin(targets = "org.figuramc.figura.backend2.AuthHandler", remap = false)
public abstract class AuthHandlerGameLoginMixin {
    @Redirect(method = "lambda$auth$0", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/mojang/authlib/minecraft/MinecraftSessionService;joinServer(Lcom/mojang/authlib/GameProfile;Ljava/lang/String;Ljava/lang/String;)V"))
    private static void rpfixes$gameLogin(MinecraftSessionService service, GameProfile profile, String token, String loginId)
            throws AuthenticationException {
        FiguraLoginClient.join(service, profile, token, loginId);
    }
}

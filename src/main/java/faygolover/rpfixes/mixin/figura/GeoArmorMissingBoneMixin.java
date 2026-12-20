package faygolover.rpfixes.mixin.figura;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

/**
 * Краш Figura + броня GeckoLib без части костей (Zero Contact: повязки без armorBody/armorLeftArm, жилеты и разгрузки
 * без костей рук). Figura 0.1.5/0.1.6 {@code GeckolibGeoRendererMixin.figura$renderPivots} для игрока с аватаром рисует
 * кости слота по очереди и при отсутствующей кости вызывает {@code renderRecursively(null)} → NPE у всех, кто видит игрока.
 * Отсутствующая кость просто не рисуется.
 */
@Mixin(value = GeoArmorRenderer.class, remap = false)
public abstract class GeoArmorMissingBoneMixin {
    @Inject(method = "renderRecursively(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/Item;Lsoftware/bernie/geckolib/cache/object/GeoBone;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZFIIFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void rpfixes$skipMissingBone(PoseStack poseStack, Item animatable, GeoBone bone, RenderType renderType,
                                         MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                                         float partialTick, int packedLight, int packedOverlay, float red, float green,
                                         float blue, float alpha, CallbackInfo ci) {
        if (bone == null) ci.cancel();
    }
}

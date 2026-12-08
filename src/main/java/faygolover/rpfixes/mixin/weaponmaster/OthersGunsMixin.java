package faygolover.rpfixes.mixin.weaponmaster;

import com.minecraftserverzone.weaponmaster.itemlayers.RenderHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import faygolover.rpfixes.fix.WeaponMasterGuns;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Weapon Master, клиент: стволы TaCZ на других игроках. Логика — {@link WeaponMasterGuns}. */
@Mixin(value = RenderHelper.class, remap = false)
public abstract class OthersGunsMixin {
    private static final int OFFHAND = 11;

    @Inject(method = "renderOtherPlayerWithItems", at = @At("HEAD"), require = 0)
    private static void rpfixes$begin(Player player, PoseStack pose, MultiBufferSource buffers, int light,
                                      HumanoidModel<LivingEntity> model, CallbackInfo ci) {
        WeaponMasterGuns.begin(player);
    }

    @Inject(method = "copyModelPartRotation(Lnet/minecraft/client/model/HumanoidModel;Lcom/mojang/blaze3d/vertex/PoseStack;I[[Ljava/lang/String;FF)V",
            at = @At("HEAD"), require = 0)
    private static void rpfixes$attach(HumanoidModel<LivingEntity> model, PoseStack pose, int slot, String[][] attachment, float a, float b,
                                       CallbackInfo ci) {
        WeaponMasterGuns.attach(slot, attachment);
    }

    /**
     * Заодно ошибка мода: поворот X предмета левой руки он прибавляет к номеру ячейки массива, а не к углу. Личная
     * настройка с таким поворотом роняла клиент всем, кто видит игрока.
     */
    @Inject(method = "uniqueSettings", at = @At("RETURN"), cancellable = true, require = 0)
    private static void rpfixes$settings(ItemStack stack, int slot, String unique, CallbackInfoReturnable<int[]> cir) {
        int[] add = WeaponMasterGuns.settings(stack, slot, unique, cir.getReturnValue());
        if (slot == OFFHAND) add[3] = 0;
        cir.setReturnValue(add);
    }

    @Inject(method = "whiteListed", at = @At("HEAD"), cancellable = true, require = 0)
    private static void rpfixes$show(ItemStack stack, String list, CallbackInfoReturnable<Boolean> cir) {
        if (WeaponMasterGuns.isGun(stack)) cir.setReturnValue(true);
    }

    @Inject(method = "renderNormalItem", at = @At("HEAD"), cancellable = true, require = 0)
    private static void rpfixes$render(int slot, LivingEntity entity, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light,
                                       ItemDisplayContext ctx, CallbackInfo ci) {
        if (WeaponMasterGuns.render(slot, entity, stack, pose, buffers, light)) ci.cancel();
    }
}

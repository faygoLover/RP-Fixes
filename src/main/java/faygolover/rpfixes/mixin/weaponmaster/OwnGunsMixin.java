package faygolover.rpfixes.mixin.weaponmaster;

import com.minecraftserverzone.weaponmaster.itemlayers.HumanoidItemLayer;
import com.minecraftserverzone.weaponmaster.setup.events_on_client.ClientOnlyForgeSetup;
import com.mojang.blaze3d.vertex.PoseStack;
import faygolover.rpfixes.fix.WeaponMasterGuns;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Weapon Master, клиент: стволы TaCZ на своём теле. Логика — {@link WeaponMasterGuns}. */
@Mixin(value = HumanoidItemLayer.class, remap = false)
public abstract class OwnGunsMixin {

    @Inject(method = "renderWithItems", at = @At("HEAD"), require = 0)
    private void rpfixes$begin(LivingEntity entity, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (entity instanceof Player p) WeaponMasterGuns.begin(p);
    }

    @Inject(method = "copyModelPartRotation", at = @At("HEAD"), require = 0)
    private void rpfixes$attach(PoseStack pose, int slot, String[][] attachment, float a, float b, CallbackInfo ci) {
        WeaponMasterGuns.attach(slot, attachment);
    }

    @Inject(method = "uniqueSettings", at = @At("RETURN"), cancellable = true, require = 0)
    private static void rpfixes$settings(ItemStack stack, int slot, CallbackInfoReturnable<int[]> cir) {
        cir.setReturnValue(WeaponMasterGuns.settings(stack, slot, ClientOnlyForgeSetup.uniqueItemDisplay, cir.getReturnValue()));
    }

    @Inject(method = "whiteListed", at = @At("HEAD"), cancellable = true, require = 0)
    private void rpfixes$show(Item item, CallbackInfoReturnable<Boolean> cir) {
        if (WeaponMasterGuns.isGun(item)) cir.setReturnValue(true);
    }

    @Inject(method = "renderNormalItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void rpfixes$render(int slot, LivingEntity entity, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light,
                                ItemDisplayContext ctx, CallbackInfo ci) {
        if (WeaponMasterGuns.render(slot, entity, stack, pose, buffers, light)) ci.cancel();
    }
}

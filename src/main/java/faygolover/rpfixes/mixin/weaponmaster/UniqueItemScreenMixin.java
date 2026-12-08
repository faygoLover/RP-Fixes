package faygolover.rpfixes.mixin.weaponmaster;

import com.minecraftserverzone.weaponmaster.gui.UniqueItemSettingScreen;
import com.minecraftserverzone.weaponmaster.setup.events_on_client.ClientOnlyForgeSetup;
import faygolover.rpfixes.fix.WeaponMasterGuns;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Weapon Master, клиент: в окне личных настроек предмета имя ствола уже вписано (первый ствол хотбара, который не в руке),
 * а новая строка сразу получает его слот. Иначе игроку пришлось бы знать id ствола и печатать его руками.
 */
@Mixin(value = UniqueItemSettingScreen.class, remap = false)
public abstract class UniqueItemScreenMixin {
    @Shadow public String text;
    @Shadow public static String textFromConfig;

    @Inject(method = "m_7856_", at = @At("TAIL"), require = 0)
    private void rpfixes$suggest(CallbackInfo ci) {
        if (this.text == null || this.text.isEmpty() || this.text.equals("empty")) rpfixes$next();
    }

    @Inject(method = "addText", at = @At("HEAD"), cancellable = true, require = 0)
    private void rpfixes$addGun(CallbackInfo ci) {
        Player p = Minecraft.getInstance().player;
        int slot = p == null ? -1 : WeaponMasterGuns.suggestSlot(p);
        if (slot < 0 || !WeaponMasterGuns.gunId(p.getInventory().getItem(slot)).toString().equals(this.text)) return;
        ClientOnlyForgeSetup.uniqueItemDisplay = ClientOnlyForgeSetup.uniqueItemDisplay + " " + this.text + ",0,0,0,0,0,0,0," + (slot + 1);
        textFromConfig = ClientOnlyForgeSetup.uniqueItemDisplay;
        this.text = "";
        rpfixes$next();
        ci.cancel();
    }

    @Unique
    private void rpfixes$next() {
        Player p = Minecraft.getInstance().player;
        int slot = p == null ? -1 : WeaponMasterGuns.suggestSlot(p);
        if (slot >= 0) this.text = WeaponMasterGuns.gunId(p.getInventory().getItem(slot)).toString();
    }
}

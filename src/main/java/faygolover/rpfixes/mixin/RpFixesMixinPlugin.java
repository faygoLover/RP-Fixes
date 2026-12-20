package faygolover.rpfixes.mixin;

import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** Вставки в чужие моды применяются, только если этот мод есть в сборке (иначе Mixin ругался бы на отсутствующие цели). */
public final class RpFixesMixinPlugin implements IMixinConfigPlugin {
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.contains(".worldedit.")) return has("worldedit");
        if (mixinClassName.contains(".bendy.")) return has("bendylib") && has("playeranimator");
        if (mixinClassName.contains(".cuffed.")) return has("cuffed") && has("playeranimator");
        if (mixinClassName.contains(".securitycraft.")) return has("securitycraft");
        if (mixinClassName.contains(".decocraft.")) return has("decocraft");
        if (mixinClassName.contains(".journeymap.")) return has("journeymap");
        if (mixinClassName.contains(".emf.")) return has("entity_model_features") && has("entity_texture_features");
        if (mixinClassName.contains(".terralith.")) return has("terralith");
        if (mixinClassName.contains(".customnpcs.")) return has("customnpcs");
        if (mixinClassName.endsWith(".figura.GeoArmorMissingBoneMixin")) return has("figura") && has("geckolib");
        if (mixinClassName.contains(".figura.")) return has("figura");
        if (mixinClassName.contains(".effortless.")) return has("effortlessbuilding");
        if (mixinClassName.contains(".anomaly.")) return has("anomaly_rephased");
        if (mixinClassName.contains(".breaching.")) return has("tacz_tactical_breaching");
        if (mixinClassName.contains(".tips.")) return has("tipsmod");
        if (mixinClassName.contains(".saflashlight.")) return has("sa_combat");
        if (mixinClassName.contains(".saweapons.")) return has("sa_combat");
        if (mixinClassName.contains(".ihs.")) return has("industrialhellscape");
        if (mixinClassName.contains(".glowsticks.")) return has("glow_sticks");
        if (mixinClassName.contains(".emotecraft.")) return has("emotecraft");
        if (mixinClassName.contains(".agoodplace.")) return has("a_good_place");
        if (mixinClassName.contains(".scpo.")) return has("scpo");
        if (mixinClassName.contains(".cybernetic.")) return has("cybernetic_system");
        if (mixinClassName.contains(".mcreator.Scpo")) return has("scpo");
        if (mixinClassName.contains(".mcreator.Mek")) return has("mekanismexplosives");
        if (mixinClassName.contains(".csaug.")) return has("csaugmentations");
        if (mixinClassName.contains(".zerocontact.")) return has("zerocontact");
        if (mixinClassName.contains(".craftedcore.")) return has("craftedcore");
        if (mixinClassName.contains(".walkers.")) return has("walkers");
        if (mixinClassName.contains(".remorphed.")) return has("remorphed") && has("craftedcore");
        if (mixinClassName.contains(".sbw.")) return has("superbwarfare");
        if (mixinClassName.contains(".butchery.")) return has("butchery");
        if (mixinClassName.contains(".clanginghowl.")) return has("clanginghowl");
        if (mixinClassName.contains(".farmandcharm.")) return has("farm_and_charm");
        if (mixinClassName.contains(".carryon.")) return has("carryon");
        if (mixinClassName.contains(".salocks.")) return has("sa_decor");
        if (mixinClassName.contains(".cufflocks.")) return has("cuffed");
        if (mixinClassName.contains(".simpleradio.")) return has("simpleradio");
        if (mixinClassName.contains(".weaponmaster.")) return has("weaponmaster_ydm") && has("tacz");
        if (mixinClassName.contains(".tacznpcs.")) return has("tacznpcs") && has("tacz");
        if (mixinClassName.contains(".tacz.")) return has("tacz");
        if (mixinClassName.contains(".exposure.")) return has("exposure");
        return true;
    }

    private static boolean has(String modId) {
        LoadingModList list = LoadingModList.get();
        return list != null && list.getModFileById(modId) != null;
    }

    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}

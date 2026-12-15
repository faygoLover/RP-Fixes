package faygolover.rpfixes.mixin.zerocontact;

import faygolover.rpfixes.FixesConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ZeroContact build-79+: SimpleModuleContainer хранит модули брони в обычном HashMap, а Netty IO-потоки итерируют
 * его при кодировании ClientboundSetEquipmentPacket (ModuleStackSync.write) — при одновременной правке это роняет
 * ConcurrentModificationException и массово кикает игроков. Заменяем на ConcurrentHashMap.
 */
@Mixin(targets = "net.zerocontact.armor.modular.container.SimpleModuleContainer", remap = false)
public abstract class SimpleModuleContainerMixin {
    @Shadow @Final @Mutable
    private Map<ResourceLocation, ItemStack> modules;

    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void rpf$concurrentModules(CallbackInfo ci) {
        if (FixesConfig.ZEROCONTACT_CONCURRENT_MODULES.get()) {
            this.modules = new ConcurrentHashMap<>(this.modules);
        }
    }
}

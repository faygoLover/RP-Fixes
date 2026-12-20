package faygolover.rpfixes.mixin.salocks;

import faygolover.rpfixes.FixesConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * SA Decor 1.0.3, сервер: каждые 5 с на каждого игрока мод перебирает лут-ящики в радиусе 20 блоков, и для «видимых»
 * ящиков (полки, многоблочные контейнеры) зовёт {@code refresh} всегда: условие {@code respawned || shouldGenerateLootOnMark}
 * истинно, даже если ничего не изменилось. Каждый вызов — setChanged, обновление блока и прямой пакет всем в 64 блоках:
 * на живом 5,3 тыс. пакетов и ~4 МБ в минуту. Пропускаем вызов, если то, что ушло бы клиентам, не изменилось с прошлого раза.
 * Настоящие изменения (выпал лут, игрок взял предмет) дают другие данные и уходят как раньше.
 */
@Pseudo
@Mixin(targets = "com.ogaba.sa_decor.common.loot.DecorLootVisualRefresh", remap = false)
public abstract class SaLootRefreshDedupMixin {
    /** Только серверный поток; слабые ключи: выгруженный блок сам выпадет. */
    @Unique private static final Map<BlockEntity, Integer> rpfixes$sent = new WeakHashMap<>();

    @Inject(method = "refresh(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;)V",
            at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void rpfixes$skipSame(Level level, BlockPos pos, BlockEntity be, CallbackInfo ci) {
        if (level == null || level.isClientSide || be == null) return;
        boolean on;
        try { on = FixesConfig.SA_LOOT_REFRESH_DEDUP.get(); } catch (IllegalStateException notLoaded) { on = true; }
        if (!on) return;
        int hash = be.getUpdateTag().hashCode() * 31 + be.getBlockState().hashCode();
        Integer last = rpfixes$sent.put(be, hash);
        if (last != null && last == hash) ci.cancel();
    }
}

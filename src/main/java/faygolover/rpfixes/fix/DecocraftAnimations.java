package faygolover.rpfixes.fix;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Decocraft 3.0.4-s5.2. Начальное состояние приходит в animName вместе с чанком. */
public final class DecocraftAnimations {
    private DecocraftAnimations() {}

    // У этих двух idle длина 0, а единственное действие animation_end — снова тот же idle.
    public static boolean stationary(String name) {
        return "animation.slot_machine.idle".equals(name) || "animation.casino_wheel.idle".equals(name);
    }

    public static void send(BlockEntity tile, SimpleChannel channel, Object message) {
        // Конструктор и загрузка NBT вызывают тот же setter, что и настоящая смена анимации.
        if (!(tile.getLevel() instanceof ServerLevel level) || tile.isRemoved()) return;
        BlockPos pos = tile.getBlockPos();
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk != null) channel.send(PacketDistributor.TRACKING_CHUNK.with(() -> chunk), message);
    }
}

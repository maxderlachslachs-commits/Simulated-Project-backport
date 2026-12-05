package foundry.veil.forge.network;

import foundry.veil.api.network.VeilPacketManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * ServiceLoader-registered {@link VeilPacketManager.Network} for Forge 1.20.1.
 *
 * <p>Each {@link #create(String, String)} builds a {@link ForgeVeilPacketManager}
 * which owns a dedicated {@code SimpleChannel}. The static sink factories build
 * {@link PacketDistributor}-backed sinks; sinks resolve which channel to send on
 * lazily, because a single send target may carry payloads from multiple mods.</p>
 *
 * <p>Registered via {@code META-INF/services/foundry.veil.api.network.VeilPacketManager$Network}.</p>
 */
public final class ForgeVeilNetwork implements VeilPacketManager.Network {

    @Override
    public VeilPacketManager create(String modId, String version) {
        return new ForgeVeilPacketManager(modId, version);
    }

    @Override
    public VeilPacketManager.PacketSink server() {
        return ForgeChannels.sink(PacketDistributor.SERVER.noArg());
    }

    @Override
    public VeilPacketManager.PacketSink player(ServerPlayer player) {
        return ForgeChannels.sink(PacketDistributor.PLAYER.with(() -> player));
    }

    @Override
    public VeilPacketManager.PacketSink all(MinecraftServer server) {
        return ForgeChannels.sink(PacketDistributor.ALL.noArg());
    }

    @Override
    public VeilPacketManager.PacketSink level(ServerLevel level) {
        return ForgeChannels.sink(PacketDistributor.DIMENSION.with(level::dimension));
    }

    @Override
    public VeilPacketManager.PacketSink around(@Nullable ServerPlayer excluded, ServerLevel level,
                                               double x, double y, double z, double radius) {
        return ForgeChannels.sink(PacketDistributor.NEAR.with(() ->
                new PacketDistributor.TargetPoint(excluded, x, y, z, radius, level.dimension())));
    }

    @Override
    public VeilPacketManager.PacketSink tracking(Entity entity) {
        return ForgeChannels.sink(PacketDistributor.TRACKING_ENTITY.with(() -> entity));
    }

    @Override
    public VeilPacketManager.PacketSink trackingAndSelf(Entity entity) {
        return ForgeChannels.sink(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity));
    }

    @Override
    public VeilPacketManager.PacketSink tracking(ServerLevel level, ChunkPos pos) {
        return ForgeChannels.sink(PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunk(pos.x, pos.z)));
    }

    @Override
    public VeilPacketManager.PacketSink tracking(ServerLevel level, BlockPos pos) {
        return this.tracking(level, new ChunkPos(pos));
    }

    @Override
    public VeilPacketManager.PacketSink tracking(ServerLevel level, BlockPos min, BlockPos max) {
        // Send to the union of chunks spanning the block range.
        return ForgeChannels.rangeSink(level, min, max);
    }

    @Override
    public VeilPacketManager.PacketSink tracking(BlockEntity blockEntity) {
        ServerLevel level = (ServerLevel) blockEntity.getLevel();
        return this.tracking(level, blockEntity.getBlockPos());
    }
}

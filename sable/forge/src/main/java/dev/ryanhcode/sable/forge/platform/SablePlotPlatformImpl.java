package dev.ryanhcode.sable.forge.platform;

import dev.ryanhcode.sable.platform.SablePlotPlatform;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ChunkDataEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * Forge 1.20.1 plot platform.
 *
 * <p>The NeoForge impl relied on two NeoForge-only chunk APIs that do not exist in Forge 1.20.1:</p>
 * <ul>
 *   <li>the auxiliary light manager ({@code LevelChunk#getAuxLightManager} /
 *       {@code LevelChunkAuxiliaryLightManager}) used for custom light NBT, and</li>
 *   <li>the data-attachment API ({@code LevelChunk#read/writeAttachmentsToNBT},
 *       {@code AttachmentHolder}).</li>
 * </ul>
 *
 * <p>Forge 1.20.1 has no direct equivalent for either (the Fabric impl likewise makes light data a
 * no-op and routes attachments through Fabric's own API). These methods are therefore no-ops here.
 * Only {@link #postLoad} has a faithful Forge mapping: it re-posts the chunk-data load event so that
 * other mods' capability deserialization runs, matching the NeoForge behaviour.</p>
 */
@ApiStatus.Internal
public class SablePlotPlatformImpl implements SablePlotPlatform {

    @Override
    public void readLightData(final CompoundTag tag, final RegistryAccess registryAccess, final LevelChunk chunk) {
        // TODO Phase2: Forge 1.20.1 has no LevelChunkAuxiliaryLightManager; custom light NBT is not persisted.
        // no-op
    }

    @Override
    public void readChunkAttachments(final CompoundTag tag, final RegistryAccess registryAccess, final LevelChunk chunk) {
        // TODO Phase2: Forge 1.20.1 has no chunk data-attachment API; nothing to read.
        // no-op
    }

    @Override
    public void postLoad(final CompoundTag tag, final LevelChunk chunk) {
        // NeoForge: ChunkDataEvent.Load(chunk, tag, net.minecraft.world.level.chunk.status.ChunkType.LEVELCHUNK)
        // Forge 1.20.1: ChunkDataEvent.Load(ChunkAccess, CompoundTag, ChunkStatus.ChunkType.LEVELCHUNK)
        MinecraftForge.EVENT_BUS.post(new ChunkDataEvent.Load(chunk, tag, ChunkStatus.ChunkType.LEVELCHUNK));
    }

    @Override
    public void writeLightData(final CompoundTag tag, final RegistryAccess registryAccess, final LevelChunk chunk) {
        // TODO Phase2: Forge 1.20.1 has no LevelChunkAuxiliaryLightManager; custom light NBT is not persisted.
        // no-op
    }

    @Override
    public void writeChunkAttachments(final CompoundTag tag, final RegistryAccess registryAccess, final LevelChunk chunk) {
        // TODO Phase2: Forge 1.20.1 has no chunk data-attachment API; nothing to write.
        // no-op
    }
}

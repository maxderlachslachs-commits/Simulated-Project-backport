package dev.ryanhcode.sable.forge.platform;

import dev.ryanhcode.sable.platform.SableChunkEventPlatform;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ChunkEvent;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public class SableChunkEventPlatformImpl implements SableChunkEventPlatform {

    @Override
    public void onClientChunkPacketReplaced(final LevelChunk chunk) {
        // NeoForge: net.neoforged.neoforge.event.level.ChunkEvent.Load(chunk, false)
        // Forge 1.20.1: net.minecraftforge.event.level.ChunkEvent.Load(ChunkAccess, boolean)
        MinecraftForge.EVENT_BUS.post(new ChunkEvent.Load(chunk, false));
    }

    /**
     * Added upstream in 2.0.5 ("Fire chunk load event for plot chunks on the server"), so mods that key off
     * ChunkEvent.Load see plot chunks too.
     */
    @Override
    public void onPlotChunkLoaded(final LevelChunk chunk) {
        // Forge 1.20.1: net.minecraftforge.event.level.ChunkEvent.Load(ChunkAccess, boolean)
        MinecraftForge.EVENT_BUS.post(new ChunkEvent.Load(chunk, false));
    }

    @Override
    public void onOldChunkInvalid(final LevelChunk chunk) {
        // no-op
    }
}

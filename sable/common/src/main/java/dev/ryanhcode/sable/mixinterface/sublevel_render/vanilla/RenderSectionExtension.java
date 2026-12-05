package dev.ryanhcode.sable.mixinterface.sublevel_render.vanilla;

import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;

/**
 * Extension applied to {@code ChunkRenderDispatcher.RenderChunk} (1.20.1 name for 1.21's
 * {@code SectionRenderDispatcher.RenderSection}).
 *
 * <p>Backport note: 1.21 {@code RenderSection} has a native {@code setCompiled(CompiledSection)}; 1.20.1
 * {@code RenderChunk} does not. We add {@link #sable$setCompiled} here (implemented in
 * {@code RenderSectionMixin} by writing the public {@code compiled} {@code AtomicReference}) so the chunked
 * render data can reset a chunk to {@code CompiledChunk.UNCOMPILED}.</p>
 */
public interface RenderSectionExtension {

    void sable$addDirtyListener(DirtyListener listener);

    void sable$setListening(boolean listening);

    /**
     * Sets the compiled chunk on this render chunk (1.20.1 has no native setter).
     */
    void sable$setCompiled(ChunkRenderDispatcher.CompiledChunk compiled);

    @FunctionalInterface
    interface DirtyListener {

        void markDirty(ChunkRenderDispatcher.RenderChunk section);
    }
}

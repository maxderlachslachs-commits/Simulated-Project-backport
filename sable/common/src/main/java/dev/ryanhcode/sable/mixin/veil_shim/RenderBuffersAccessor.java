package dev.ryanhcode.sable.mixin.veil_shim;

import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.SortedMap;

/**
 * Exposes the vanilla {@link RenderBuffers} fixed-buffer map for the Veil shim's fixed-buffer
 * backport ({@code foundry.veil.impl.client.render.VeilRenderTypeStageHandler}).
 *
 * <p>Upstream Veil's platform handlers ({@code NeoForgeRenderTypeStageHandler} /
 * {@code FabricRenderTypeStageHandler}) use exactly this accessor to give registered render types
 * a dedicated builder inside the vanilla immediate buffer source; the map instance is shared with
 * {@code MultiBufferSource.immediateWithBuffers}, so entries added after construction take effect
 * immediately. 1.20.1: field and declared type ({@code SortedMap<RenderType, BufferBuilder>}) are
 * identical to 1.21, only the builder class differs (BufferBuilder vs ByteBufferBuilder).</p>
 */
@Mixin(RenderBuffers.class)
public interface RenderBuffersAccessor {

    @Accessor("fixedBuffers")
    SortedMap<RenderType, BufferBuilder> sable$getFixedBuffers();
}

package dev.ryanhcode.sable.mixin.veil_shim;

import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/**
 * Exposes the vanilla immediate buffer source internals for the Veil shim's stage-flush logic
 * ({@code foundry.veil.impl.client.render.VeilStageBufferSource}).
 *
 * <p>The recording wrapper handed to {@code VeilRenderLevelStageEvent} listeners needs two things
 * from the real source: the shared fallback {@code builder} and the {@code fixedBuffers} map (to
 * seed its inherited super-fields with the real instances, and to skip render types that own a
 * dedicated fixed builder when flushing the types listeners requested — those are drawn by
 * {@code VeilRenderTypeStageHandler#endStageBatches} / vanilla at their own flush points).</p>
 *
 * <p>1.20.1: field names {@code builder} / {@code fixedBuffers} and declared types
 * ({@code BufferBuilder}, {@code Map<RenderType, BufferBuilder>}) javap-verified against the
 * forge-1.20.1-47.1.43 mapped jar.</p>
 */
@Mixin(MultiBufferSource.BufferSource.class)
public interface BufferSourceAccessor {

    @Accessor("builder")
    BufferBuilder sable$getSharedBuilder();

    @Accessor("fixedBuffers")
    Map<RenderType, BufferBuilder> sable$getFixedBuffers();
}

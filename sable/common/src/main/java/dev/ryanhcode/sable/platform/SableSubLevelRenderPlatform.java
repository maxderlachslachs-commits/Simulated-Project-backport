package dev.ryanhcode.sable.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ryanhcode.sable.sublevel.render.vanilla.SingleBlockSubLevelWrapper;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Loader-specific hooks for single-block sub-level rendering.
 *
 * <p>Ported verbatim (signature-wise) from the 1.21.1 common interface; the Forge 1.20.1 implementation
 * lives in {@code dev.ryanhcode.sable.forge.platform.SableSubLevelRenderPlatformImpl} and uses the
 * Forge model-data / {@code ChunkRenderTypeSet} extensions, which have the same shape as the NeoForge
 * ones the original targeted.</p>
 */
@ApiStatus.Internal
public interface SableSubLevelRenderPlatform {
    SableSubLevelRenderPlatform INSTANCE = SablePlatformUtil.load(SableSubLevelRenderPlatform.class);

    void tesselateBlock(
            final SingleBlockSubLevelWrapper blockAndTintGetter,
            final BakedModel bakedModel,
            final BlockState blockState,
            final BlockPos pos,
            final PoseStack poseStack,
            final VertexConsumer vertexConsumer,
            final RandomSource randomSource,
            final long seed,
            final int packedOverlay,
            final @Nullable RenderType renderType);

    List<RenderType> getRenderLayers(
            final SingleBlockSubLevelWrapper blockAndTintGetter,
            final BakedModel bakedModel,
            final BlockState blockState,
            final BlockPos pos,
            final RandomSource randomSource);

    void tryAddFlywheelVisual(final BlockEntity blockEntity);

    /**
     * The box a block entity's renderer may draw into, in its own level's coordinates.
     *
     * <p>Loader-specific because it is a loader extension, not vanilla: Forge 1.20.1 puts
     * {@code getRenderBoundingBox()} on {@code IForgeBlockEntity}. Sub-level block entities are drawn from the
     * live chunk maps rather than from in-frustum sections, so the dispatcher culls them itself and needs the
     * same box vanilla would cull a world block entity with.</p>
     */
    net.minecraft.world.phys.AABB getRenderBoundingBox(final BlockEntity blockEntity);
}

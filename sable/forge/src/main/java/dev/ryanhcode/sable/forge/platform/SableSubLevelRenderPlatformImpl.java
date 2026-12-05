package dev.ryanhcode.sable.forge.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ryanhcode.sable.forge.compatibility.flywheel.FlywheelCompatForge;
import dev.ryanhcode.sable.platform.SableSubLevelRenderPlatform;
import dev.ryanhcode.sable.sublevel.render.vanilla.SingleBlockSubLevelWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Forge 1.20.1 implementation of the single-block render platform.
 *
 * <p>Mirrors the NeoForge impl: Forge 1.20.1 exposes the same {@code ChunkRenderTypeSet} extension
 * ({@code BakedModel#getRenderTypes(BlockState, RandomSource, ModelData)}) and the same
 * {@code ModelBlockRenderer#tesselateWithoutAO(... ModelData, RenderType)} overload. Two mapping
 * differences from NeoForge:</p>
 * <ul>
 *   <li>{@code BlockRenderDispatcher#modelRenderer} is private in Forge 1.20.1 — we use the public
 *       accessor {@code getModelRenderer()} instead of the field.</li>
 *   <li>Forge 1.20.1 has no {@code Level#getModelData(BlockPos)} / {@code BlockAndTintGetter#getModelData}
 *       (those are NeoForge additions), which is what the NeoForge impl calls. Model data is instead
 *       resolved the way Forge 1.20.1 expects — from the block entity, then refined by the model — via
 *       {@link #sable$modelData}. Passing {@link ModelData#EMPTY} here (as this class did until
 *       2026-08-18) is NOT a harmless simplification: a block whose appearance is carried ENTIRELY by
 *       model data renders with nothing to draw. Create's copycats are the loud case — their material
 *       lives only in model data, so on a single-block sub-level they came out solid black.</li>
 * </ul>
 *
 * <p>Flywheel integration routes through {@code FlywheelCompatForge} (BATCH4): when Flywheel is
 * present, single-block sub-level block entities are handed to the visualization manager so kinetics
 * on ships get flywheel visuals instead of losing render.</p>
 */
@ApiStatus.Internal
public class SableSubLevelRenderPlatformImpl implements SableSubLevelRenderPlatform {

    @Override
    public void tesselateBlock(final SingleBlockSubLevelWrapper blockAndTintGetter, final BakedModel bakedModel, final BlockState blockState, final BlockPos pos, final PoseStack poseStack, final VertexConsumer vertexConsumer, final RandomSource randomSource, final long seed, final int packedOverlay, final @Nullable RenderType renderType) {
        final ModelData modelData = sable$modelData(blockAndTintGetter, bakedModel, blockState, pos);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().tesselateWithoutAO(blockAndTintGetter, bakedModel, blockState, pos, poseStack, vertexConsumer, true, randomSource, seed, packedOverlay, modelData, renderType);
    }

    @Override
    public List<RenderType> getRenderLayers(final SingleBlockSubLevelWrapper blockAndTintGetter, final BakedModel bakedModel, final BlockState blockState, final BlockPos pos, final RandomSource randomSource) {
        return bakedModel.getRenderTypes(blockState, randomSource, sable$modelData(blockAndTintGetter, bakedModel, blockState, pos)).asList();
    }

    /**
     * Resolves the Forge model data for a block on a single-block sub-level.
     *
     * <p>Same two steps Forge's own chunk compiler performs, and the same pair this codebase already
     * uses in {@code mixin/compatibility/create/schematics/SchematicRendererMixin}: seed from the block
     * entity, then let the model refine it. The {@code getModelData} call is what populates
     * model-data-driven models such as Create's copycats.</p>
     *
     * <p>The lookup is deliberately not cached: a single-block sub-level is one block, and its data
     * must track material changes made while the sub-level is airborne.</p>
     */
    private static ModelData sable$modelData(final SingleBlockSubLevelWrapper blockAndTintGetter, final BakedModel bakedModel, final BlockState blockState, final BlockPos pos) {
        final BlockEntity blockEntity = blockAndTintGetter.getBlockEntity(pos);
        final ModelData fromBlockEntity = blockEntity != null ? blockEntity.getModelData() : ModelData.EMPTY;
        return bakedModel.getModelData(blockAndTintGetter, pos, blockState, fromBlockEntity);
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(final BlockEntity blockEntity) {
        return blockEntity.getRenderBoundingBox();
    }

    @Override
    public void tryAddFlywheelVisual(final BlockEntity blockEntity) {
        if (FlywheelCompatForge.FLYWHEEL_LOADED) {
            FlywheelCompatForge.tryAddVisual(blockEntity);
        }
    }
}

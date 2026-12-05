package dev.ryanhcode.sable.mixin.dynamic_directional_shading;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.dynamic_directional_shading.ModelBlockRendererCacheExtension;
import dev.ryanhcode.sable.render.dynamic_shade.SableDynamicDirectionalShading;
import dev.ryanhcode.sable.render.dynamic_shade.SubLevelVertexConsumer;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Bakes sub-level chunk meshes without vanilla directional shading so the custom {@code sable_chunk_*} shader
 * can re-derive it from the transformed normal each frame.
 *
 * <ul>
 *   <li>{@code tesselateBlock} HEAD/RETURN set the per-thread {@code onSubLevel} flag on
 *       {@link ModelBlockRenderer.Cache} based on whether the block being meshed lives in a sub-level plot.
 *       This covers the chunked path (worker threads, via {@code BlockRenderDispatcher.renderBatched}); the
 *       single-block path sets the flag directly in {@code VanillaSubLevelRenderDispatcher.drawSingleBlockLayer}
 *       because it calls {@code tesselateWithoutAO} without going through {@code tesselateBlock}.</li>
 *   <li>{@code putQuadData} wraps the outgoing {@link VertexConsumer} with {@link SubLevelVertexConsumer} while
 *       {@code onSubLevel}, forcing unshaded quads' normals straight up.</li>
 *   <li>{@code renderModelFaceFlat}'s {@code getShade(Direction, boolean)} is forced to {@code 1.0} while
 *       {@code onSubLevel}, removing the baked flat directional shade (the AO branch is handled by
 *       {@link AmbientOcclusionFaceMixin}).</li>
 * </ul>
 *
 * <p>{@code ModelBlockRenderer.CACHE} is opened via {@code sable.accesswidener}. The 1.20.1 replacement for
 * upstream's {@code SectionCompilerMixin} is these two {@code tesselateBlock} injectors ({@code SectionCompiler}
 * does not exist on 1.20.1).</p>
 */
@Mixin(ModelBlockRenderer.class)
public class ModelBlockRendererMixin {

    // NOTE: an @Inject handler must declare EITHER none OR ALL of the target's parameters — a prefix subset is
    // an InvalidInjectionException at apply time (this previously failed the whole mixin, logged at startup).
    @Inject(method = "tesselateBlock", at = @At("HEAD"), require = 1)
    private void sable$onSubLevelFlagOn(final BlockAndTintGetter level, final BakedModel model, final BlockState state, final BlockPos pos, final PoseStack poseStack, final VertexConsumer consumer, final boolean checkSides, final RandomSource random, final long seed, final int packedOverlay, final CallbackInfo ci) {
        final ModelBlockRendererCacheExtension cache = (ModelBlockRendererCacheExtension) ModelBlockRenderer.CACHE.get();

        if (!SableDynamicDirectionalShading.isEnabled()) {
            cache.sable$setOnSubLevel(false);
            return;
        }

        final ClientLevel clientLevel = Minecraft.getInstance().level;
        if (clientLevel == null) {
            cache.sable$setOnSubLevel(false);
            return;
        }

        final SubLevelContainer container = SubLevelContainer.getContainer(clientLevel);
        final LevelPlot plot = container == null ? null : container.getPlot(pos.getX() >> 4, pos.getZ() >> 4);
        cache.sable$setOnSubLevel(plot != null);
    }

    @Inject(method = "tesselateBlock", at = @At("RETURN"), require = 1)
    private void sable$onSubLevelFlagOff(final CallbackInfo ci) {
        ((ModelBlockRendererCacheExtension) ModelBlockRenderer.CACHE.get()).sable$setOnSubLevel(false);
    }

    @ModifyVariable(method = "putQuadData", at = @At("HEAD"), ordinal = 0, argsOnly = true, require = 1)
    private VertexConsumer sable$wrapConsumer(final VertexConsumer value) {
        return SableDynamicDirectionalShading.isEnabled() && ((ModelBlockRendererCacheExtension) ModelBlockRenderer.CACHE.get()).sable$getOnSubLevel()
                ? new SubLevelVertexConsumer(value)
                : value;
    }

    @WrapOperation(method = "renderModelFaceFlat", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/BlockAndTintGetter;getShade(Lnet/minecraft/core/Direction;Z)F"), require = 1)
    private float sable$flatShade(final BlockAndTintGetter instance, final Direction direction, final boolean cull, final Operation<Float> original) {
        final boolean onSubLevel = SableDynamicDirectionalShading.isEnabled() && ((ModelBlockRendererCacheExtension) ModelBlockRenderer.CACHE.get()).sable$getOnSubLevel();
        return onSubLevel ? 1.0f : original.call(instance, direction, cull);
    }
}

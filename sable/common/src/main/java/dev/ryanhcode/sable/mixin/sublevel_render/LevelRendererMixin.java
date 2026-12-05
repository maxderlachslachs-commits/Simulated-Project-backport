package dev.ryanhcode.sable.mixin.sublevel_render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.dispatcher.SubLevelRenderDispatcher;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Phase-2 S1: draws single-block sub-levels as real, textured block models at their interpolated world pose.
 *
 * <p>This replaces the throwaway {@code debug.LevelRendererProbeMixin}. It reuses the exact hook the probe
 * proved on 1.20.1: {@code LevelRenderer#renderChunkLayer(RenderType, PoseStack, double, double, double,
 * Matrix4f)} at {@code TAIL}, with the modelview taken from {@code poseStack.last().pose()} (camera rotation)
 * and the projection from the {@code projectionMatrix} argument.</p>
 *
 * <p>1.20.1 renders chunk layers in the order solid → cutout_mipped → cutout → translucent. On every layer
 * we register it with the dispatcher (which defers single-block geometry); once the final ({@code translucent})
 * layer has been drawn we flush all collected single-block layers via {@code renderAfterSections}. Multi-block
 * (chunked) sub-levels are skipped — that is S2.</p>
 */
@Mixin(value = LevelRenderer.class, priority = 1002) // after Flywheel, matching upstream
public abstract class LevelRendererMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private @Nullable ClientLevel level;

    /**
     * Ported verbatim from upstream {@code (Physics Engine)Stable/common/src/main/java/dev/ryanhcode/sable/
     * mixin/sublevel_render/LevelRendererMixin.java} lines 28-36 ({@code sable$allChanged}).
     * {@code LevelRenderer#allChanged} is unchanged between 1.21 and 1.20.1, so no translation was needed.
     */
    @Inject(method = "allChanged", at = @At("TAIL"))
    private void sable$allChanged(final CallbackInfo ci) {
        if (this.level == null) {
            return;
        }

        SubLevelRenderDispatcher.get().rebuild(((ClientSubLevelContainer) ((SubLevelContainerHolder) this.level).sable$getPlotContainer()).getAllSubLevels());
    }

    /**
     * Drives per-frame compilation of dirty sub-level sections. 1.20.1's method is {@code compileChunks(Camera)}
     * (1.21 renamed it {@code compileSections}). Single-block render data no-ops here; chunked render data
     * schedules/flushes its dirty {@code RenderChunk}s through the vanilla chunk dispatcher.
     */
    @Inject(method = "compileChunks", at = @At("TAIL"), require = 0)
    private void sable$compileChunks(final Camera camera, final CallbackInfo ci) {
        if (this.level == null) {
            return;
        }

        final SubLevelContainerHolder holder = (SubLevelContainerHolder) this.level;
        final ClientSubLevelContainer container = (ClientSubLevelContainer) holder.sable$getPlotContainer();
        if (container == null) {
            return;
        }

        final RenderRegionCache renderRegionCache = new RenderRegionCache();
        final PrioritizeChunkUpdates chunkUpdates = this.minecraft.options.prioritizeChunkUpdates().get();

        for (final ClientSubLevel sublevel : container.getAllSubLevels()) {
            // Null-guard: a sub-level freshly allocated by a packet may not have render data yet.
            if (sublevel.getRenderData() != null) {
                sublevel.getRenderData().compileSections(chunkUpdates, renderRegionCache, camera);
            }
        }
    }

    @Inject(method = "renderChunkLayer", at = @At("TAIL"), require = 0)
    private void sable$renderSubLevels(final RenderType renderType, final PoseStack poseStack,
                                       final double camX, final double camY, final double camZ,
                                       final Matrix4f projectionMatrix, final CallbackInfo ci) {
        if (this.level == null) {
            return;
        }

        final SubLevelContainerHolder holder = (SubLevelContainerHolder) this.level;
        final ClientSubLevelContainer container = (ClientSubLevelContainer) holder.sable$getPlotContainer();
        if (container == null) {
            return;
        }

        final Iterable<ClientSubLevel> sublevels = sable$onlyFinalized(container.getAllSubLevels());

        // Modelview = camera rotation (the chunk-layer PoseStack); projection from the hook argument.
        final Matrix4f modelView = new Matrix4f(poseStack.last().pose());
        final float partialTicks = this.minecraft.getFrameTime();

        final SubLevelRenderDispatcher dispatcher = SubLevelRenderDispatcher.get();

        // Register this layer (single-block geometry is deferred and batched per layer).
        dispatcher.renderSectionLayer(sublevels, renderType, null, camX, camY, camZ, modelView, projectionMatrix, partialTicks);

        // The translucent pass is the last chunk layer drawn each frame; flush the deferred single-block draws.
        if (renderType == RenderType.translucent()) {
            dispatcher.renderAfterSections(sublevels, camX, camY, camZ, modelView, projectionMatrix, partialTicks);
        }
    }

    /**
     * 1.20.1 backport guard ((re)assembly seam): only render sub-levels that are FINALIZED (all initial data —
     * chunks, bounds, poses — received) and have render data. A (re)assembled contraption arrives as a brand-new
     * client sub-level whose StartTracking/chunk-data/finalize packets can land across several frames; drawing it
     * mid-sync renders INVALID/PARTIAL data (empty or half-populated plot at ~20.48M plot coords) for those
     * frames. Compiling (sable$compileChunks above) intentionally stays UNfiltered so the data is baked and ready
     * the moment finalize lands.
     */
    @org.spongepowered.asm.mixin.Unique
    private static Iterable<ClientSubLevel> sable$onlyFinalized(final Iterable<ClientSubLevel> all) {
        final java.util.List<ClientSubLevel> ready = new java.util.ArrayList<>();
        for (final ClientSubLevel sublevel : all) {
            if (sublevel.isFinalized() && sublevel.getRenderData() != null) {
                ready.add(sublevel);
            }
        }
        return ready;
    }
}

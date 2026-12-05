package foundry.veil.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import foundry.veil.api.client.render.MatrixStack;
import foundry.veil.api.event.VeilAddShaderPreProcessorsEvent;
import foundry.veil.api.event.VeilRegisterFixedBuffersEvent;
import foundry.veil.api.event.VeilRenderLevelStageEvent;
import foundry.veil.impl.client.render.VeilRenderTypeStageHandler;
import foundry.veil.impl.client.render.VeilStageBufferSource;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import org.joml.Matrix4fc;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Minimal backport shim for Veil's cross-platform event registration entry point.
 *
 * <p>The real 1.21 implementation is discovered via ServiceLoader and bridges to the loader's event
 * bus. On 1.20.1 the render-level-stage event is LIVE: registrations are retained and the sable
 * forge module fires them from a {@code RenderLevelStageEvent} listener
 * ({@code SableForgeClientEvents}), so consumers like the physics-staff selection overlay work.
 * The fixed-buffer event is LIVE too: registrations are queued into
 * {@link VeilRenderTypeStageHandler}, which mirrors upstream Veil by giving each registered render
 * type a dedicated builder inside the vanilla {@code RenderBuffers} immediate and drawing it
 * ({@code endBatch}) right after its stage's listeners fire. Only the shader-preprocessor event
 * remains dormant (its pipeline is part of the deferred Veil render backend).</p>
 */
public interface VeilEventPlatform {

    VeilEventPlatform INSTANCE = new VeilEventPlatform() {
    };

    /** Retained render-stage subscribers, fired by the sable forge bridge each level render stage. */
    List<VeilRenderLevelStageEvent> RENDER_LEVEL_STAGE_LISTENERS = new CopyOnWriteArrayList<>();

    default void onVeilRenderLevelStage(final VeilRenderLevelStageEvent event) {
        RENDER_LEVEL_STAGE_LISTENERS.add(event);
    }

    default void onVeilAddShaderProcessors(final VeilAddShaderPreProcessorsEvent event) {
        // TODO 1.20.1 Veil-render deferred: never fired (no shader pipeline on the shim).
    }

    default void onVeilRegisterFixedBuffers(final VeilRegisterFixedBuffersEvent event) {
        // 1.20.1: LIVE. Queued and lazily run on the render thread (RenderBuffers may not exist yet
        // at mod-init); see VeilRenderTypeStageHandler for the upstream-matching implementation.
        VeilRenderTypeStageHandler.addListener(event);
    }

    /**
     * Fires the retained render-stage listeners, then draws the fixed buffers registered for this
     * stage (upstream Veil's post-event {@code endBatch} loop). Invoked by the sable forge bridge
     * ({@code SableForgeClientEvents#onRenderLevelStage}) with arguments assembled from Forge's
     * {@code RenderLevelStageEvent}.
     */
    static void fireRenderLevelStage(final VeilRenderLevelStageEvent.Stage stage,
                                     final LevelRenderer levelRenderer,
                                     final MultiBufferSource.BufferSource bufferSource,
                                     final PoseStack poseStack,
                                     final Matrix4fc frustumMatrix,
                                     final Matrix4fc projectionMatrix,
                                     final int renderTick,
                                     final float partialTicks,
                                     final Camera camera,
                                     final Frustum frustum) {
        // 1.20.1: apply queued registerFixedBuffer(...) calls first — render thread, RenderBuffers
        // guaranteed to exist here, and the earliest stage (AFTER_SKY) precedes all buffered geometry.
        VeilRenderTypeStageHandler.processPendingRegistrations();

        if (!RENDER_LEVEL_STAGE_LISTENERS.isEmpty()) {
            final MatrixStack matrixStack = MatrixStack.of(poseStack);
            // 1.20.1: listeners may draw NON-fixed render types (e.g. the physics-staff lock icon)
            // into the shared fallback builder, and the late Forge stages fire after vanilla's last
            // catch-all flush — so those batches must be ended here or they render a frame late /
            // never. A blind endLastBatch() is WRONG for that: it flushes whatever batch was last
            // started on the shared builder, including partially-filled batches unrelated renderers
            // still have open mid-frame (=> ghost-preview garbage triangles, vanishing sub-level BER
            // geometry). Instead, hand listeners a recording wrapper and afterwards endBatch()
            // exactly the types they requested — vanilla's per-type guard makes that a no-op unless
            // the listener's own batch is still the open one. See VeilStageBufferSource.
            final VeilStageBufferSource recordingSource = new VeilStageBufferSource(bufferSource);
            for (final VeilRenderLevelStageEvent listener : RENDER_LEVEL_STAGE_LISTENERS) {
                listener.onRenderLevelStage(stage, levelRenderer, recordingSource, matrixStack, frustumMatrix,
                        projectionMatrix, renderTick, partialTicks, camera, frustum);
            }
            recordingSource.endRecordedBatches();
        }

        VeilRenderTypeStageHandler.endStageBatches(stage, bufferSource);
    }
}

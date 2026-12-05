package foundry.veil.api.event;

import foundry.veil.api.client.render.MatrixStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import org.joml.Matrix4fc;

/**
 * Minimal backport shim for Veil's level render stage event.
 *
 * <p>1.21 &rarr; 1.20.1 signature translation: the {@code DeltaTracker} parameter (added in 1.21)
 * is replaced with a plain {@code float partialTicks}, which is what 1.20.1 render code passes
 * around anyway. Handler signatures in Aeronautics are adapted to match.</p>
 *
 * <p>1.20.1: LIVE — the sable forge bridge ({@code SableForgeClientEvents#onRenderLevelStage})
 * maps Forge's {@code RenderLevelStageEvent} stages onto these and fires the retained listeners
 * via {@code VeilEventPlatform#fireRenderLevelStage}; {@link Stage#AFTER_CLOUDS} has no Forge
 * 1.20.1 equivalent and never fires.</p>
 */
@FunctionalInterface
public interface VeilRenderLevelStageEvent {

    void onRenderLevelStage(Stage stage,
                            LevelRenderer levelRenderer,
                            MultiBufferSource.BufferSource bufferSource,
                            MatrixStack matrixStack,
                            Matrix4fc frustumMatrix,
                            Matrix4fc projectionMatrix,
                            int renderTick,
                            float partialTicks,
                            Camera camera,
                            Frustum frustum);

    /**
     * The world render stages Veil exposes, in frame order (canonical upstream set).
     */
    enum Stage {
        AFTER_SKY,
        AFTER_SOLID_BLOCKS,
        AFTER_CUTOUT_MIPPED_BLOCKS,
        AFTER_CUTOUT_BLOCKS,
        AFTER_ENTITIES,
        AFTER_BLOCK_ENTITIES,
        AFTER_TRANSLUCENT_BLOCKS,
        AFTER_TRIPWIRE_BLOCKS,
        AFTER_PARTICLES,
        AFTER_CLOUDS,
        AFTER_WEATHER,
        AFTER_LEVEL
    }
}

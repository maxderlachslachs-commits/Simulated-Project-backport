package dev.eriksonn.aeronautics.content.blocks.hot_air.balloon.effect;

import dev.eriksonn.aeronautics.Aeronautics;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import foundry.veil.api.event.VeilRenderLevelStageEvent;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fc;

/**
 * TODO 1.20.1 Veil-render deferred: the whole heat-overlay pass depends on the custom
 * {@code aeronautics:hot_air_overlay} Veil shader and the {@code aeronautics:soft_light} post
 * pipeline, neither of which exists on the shim (no VeilRenderSystem.setShader / ShaderProgram /
 * ShaderUniformAccess, PostProcessingManager is a no-op). The stage handler stays registered but
 * exits before allocating the overlay FBO, so balloons simply render without the heat shimmer.
 * The original pass: bind overlay FBO -> draw HeatedCulledRenderRegions with the hot_air_overlay
 * shader (Scroll / CutoffY uniforms per balloon fill) -> run the soft_light post pipeline over it.
 */
public class ClientBalloonEffectRenderer {

    @SuppressWarnings("unused") // kept for the deferred Veil pass
    private static final ResourceLocation FBO_ID = Aeronautics.path("soft_light");
    @SuppressWarnings("unused")
    private static final ResourceLocation POST_SHADER_ID = Aeronautics.path("soft_light");

    @SuppressWarnings("unused")
    private static final ResourceLocation SIDE_TEXTURE = Aeronautics.path("textures/special/heat_overlay.png");
    @SuppressWarnings("unused")
    private static final ResourceLocation TOP_TEXTURE = Aeronautics.path("textures/special/lava_still.png");

    @SuppressWarnings("unused")
    private static final ResourceLocation SHADER_ID = Aeronautics.path("hot_air_overlay");

    @Nullable
    private static AdvancedFbo overlayFbo;

    public static void onRenderLevelStage(final VeilRenderLevelStageEvent.Stage stage,
                                          final Matrix4fc frustumMatrix,
                                          final Matrix4fc projectionMatrix,
                                          final int renderTick) {
        if (stage != VeilRenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) {
            return;
        }

        // TODO 1.20.1 Veil-render deferred: heat-overlay shader pass skipped (see class javadoc).
        freeFbo();
    }

    private static void freeFbo() {
        if (overlayFbo != null) {
            overlayFbo.free();
        }

        overlayFbo = null;
    }
}

package foundry.veil.api.client.render.post;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Minimal backport shim for Veil's post-processing manager.
 *
 * <p>Post pipelines are data-driven Veil shaders; without the Veil pipeline no pipeline ever
 * loads, so {@link #getPipeline} is always {@code null} and {@link #runPipeline} is a no-op (it
 * also tolerates the {@code null} pipeline some call sites pass unguarded). Call sites are written
 * against this nullability, so diagram / end-sea rendering silently skips its post passes.</p>
 *
 * <p>TODO 1.20.1 Veil-render deferred: diagram outline + end-sea shadow spread post passes.</p>
 */
public class PostProcessingManager {

    private static final PostPipeline.Context NO_OP_CONTEXT = (name, framebuffer) -> {
    };

    public @Nullable PostPipeline getPipeline(final ResourceLocation name) {
        return null;
    }

    public void runPipeline(final @Nullable PostPipeline pipeline, final boolean resetState) {
        // TODO 1.20.1 Veil-render deferred: no post-processing pipeline to run.
    }

    public PostPipeline.Context getPostPipelineContext() {
        return NO_OP_CONTEXT;
    }
}

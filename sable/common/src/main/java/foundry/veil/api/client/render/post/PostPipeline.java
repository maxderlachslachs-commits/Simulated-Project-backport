package foundry.veil.api.client.render.post;

import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import foundry.veil.api.client.render.shader.uniform.ShaderUniform;
import net.minecraft.resources.ResourceLocation;

/**
 * Minimal backport shim for Veil's post-processing pipeline handle.
 *
 * <p>The shim's {@code PostProcessingManager#getPipeline} always returns {@code null} (post
 * pipelines are data-driven Veil shaders), so no implementation of this interface exists at
 * runtime — it is the compile-time shape for null-guarded call sites.</p>
 *
 * <p>TODO 1.20.1 Veil-render deferred: real post pipelines require the Veil shader pipeline.</p>
 */
public interface PostPipeline {

    ShaderUniform getUniformSafe(String name);

    interface Context {

        void setFramebuffer(ResourceLocation name, AdvancedFbo framebuffer);
    }
}

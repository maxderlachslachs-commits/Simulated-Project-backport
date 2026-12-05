package foundry.veil.api.client.render;

import foundry.veil.api.client.render.dynamicbuffer.DynamicBufferManger;
import foundry.veil.api.client.render.framebuffer.FramebufferManager;
import foundry.veil.api.client.render.post.PostProcessingManager;

/**
 * Minimal backport shim for Veil's central renderer accessor.
 *
 * <p>Hands out the shim manager singletons ({@link FramebufferManager} always misses,
 * {@link PostProcessingManager} never runs a pipeline, {@link DynamicBufferManger} passes
 * framebuffers through, {@link CameraMatrices} is stateless). Obtained via
 * {@link VeilRenderSystem#renderer()}.</p>
 */
public class VeilRenderer {

    private final FramebufferManager framebufferManager = new FramebufferManager();
    private final PostProcessingManager postProcessingManager = new PostProcessingManager();
    private final DynamicBufferManger dynamicBufferManger = new DynamicBufferManger();
    private final CameraMatrices cameraMatrices = new CameraMatrices();

    VeilRenderer() {
    }

    public FramebufferManager getFramebufferManager() {
        return this.framebufferManager;
    }

    public PostProcessingManager getPostProcessingManager() {
        return this.postProcessingManager;
    }

    public DynamicBufferManger getDynamicBufferManger() {
        return this.dynamicBufferManger;
    }

    public CameraMatrices getCameraMatrices() {
        return this.cameraMatrices;
    }
}

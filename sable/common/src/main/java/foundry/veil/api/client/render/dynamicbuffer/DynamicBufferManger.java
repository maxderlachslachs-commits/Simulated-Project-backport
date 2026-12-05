package foundry.veil.api.client.render.dynamicbuffer;

import foundry.veil.api.client.render.framebuffer.AdvancedFbo;

/**
 * Minimal backport shim for Veil's dynamic buffer manager (upstream's spelling).
 *
 * <p>Real Veil swaps in an expanded framebuffer carrying extra dynamic attachments (normals,
 * albedo, ...) when they are active. The shim has no dynamic buffers, so the draw target is always
 * the framebuffer you already have.</p>
 */
public class DynamicBufferManger {

    /**
     * @return the framebuffer to actually draw into in place of {@code framebuffer}
     */
    public AdvancedFbo getDynamicFbo(final AdvancedFbo framebuffer) {
        return framebuffer;
    }
}

package foundry.veil.api.client.render.shader.uniform;

/**
 * Minimal backport shim for Veil's shader uniform accessor.
 *
 * <p>Returned by the shim's {@code PostPipeline#getUniformSafe} so uniform-setting call chains
 * compile; with no Veil shader pipeline behind it, every setter is a no-op. Only the setter
 * overloads Aeronautics actually calls are mirrored.</p>
 */
public class ShaderUniform {

    public void setFloat(final float value) {
        // TODO 1.20.1 Veil-render deferred: no live GL uniform behind the shim.
    }

    public void setVector(final float x, final float y) {
        // TODO 1.20.1 Veil-render deferred: no live GL uniform behind the shim.
    }

    public void setVector(final float x, final float y, final float z, final float w) {
        // TODO 1.20.1 Veil-render deferred: no live GL uniform behind the shim.
    }
}

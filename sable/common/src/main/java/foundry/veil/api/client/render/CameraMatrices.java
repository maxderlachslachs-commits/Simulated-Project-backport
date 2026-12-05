package foundry.veil.api.client.render;

/**
 * Minimal backport shim for Veil's {@code CameraMatrices}.
 *
 * <p>In the original this wraps a uniform buffer of camera matrices shared with Veil shaders. The
 * shim has no Veil shader pipeline, so there is no GPU state to save or restore —
 * {@link #backup(CameraMatrices)} / {@link #restore(CameraMatrices)} are behaviourally-correct
 * no-ops: the call sites (diagram sub-level rendering) already save and restore the vanilla
 * projection and model-view matrices through {@code RenderSystem} themselves.</p>
 */
public class CameraMatrices {

    /**
     * Copies this state into {@code store} so it can be restored later.
     */
    public void backup(final CameraMatrices store) {
        // TODO 1.20.1 Veil-render deferred: no camera UBO behind the shim.
    }

    /**
     * Restores the state previously captured into {@code store}.
     */
    public void restore(final CameraMatrices store) {
        // TODO 1.20.1 Veil-render deferred: no camera UBO behind the shim.
    }
}

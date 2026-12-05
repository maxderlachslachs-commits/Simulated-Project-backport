package foundry.veil.api.client.render;

/**
 * Minimal backport shim for Veil's level perspective renderer.
 *
 * <p>The real renderer draws the level from arbitrary extra perspectives; call sites only ask
 * whether such a pass is in flight to avoid recursive rendering. The shim never renders
 * perspectives, so this is always {@code false} and the guarded paths simply run.</p>
 */
public final class VeilLevelPerspectiveRenderer {

    private VeilLevelPerspectiveRenderer() {
    }

    public static boolean isRenderingPerspective() {
        return false;
    }
}

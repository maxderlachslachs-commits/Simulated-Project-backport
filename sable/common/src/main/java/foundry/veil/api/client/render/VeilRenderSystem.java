package foundry.veil.api.client.render;

/**
 * Minimal backport shim for Veil's {@code VeilRenderSystem} entry point.
 *
 * <p>Only {@link #renderer()} is mirrored — Aeronautics reaches every shimmed manager through it.
 * Veil shader binding ({@code setShader}) is intentionally absent: the one call site was a
 * Veil-shader visual (end-sea layers) that is deferred on 1.20.1.</p>
 */
public final class VeilRenderSystem {

    private static final VeilRenderer RENDERER = new VeilRenderer();

    private VeilRenderSystem() {
    }

    public static VeilRenderer renderer() {
        return RENDERER;
    }
}

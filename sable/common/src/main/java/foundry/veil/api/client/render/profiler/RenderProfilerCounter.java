package foundry.veil.api.client.render.profiler;

/**
 * Minimal backport shim for Veil's render profiler counter enum.
 *
 * <p>Only {@link #STANDARD_GEOMETRY} is referenced by the single-block path (as the counter argument to
 * {@link VeilRenderProfiler#push}); the profiler itself is a no-op here, so the value carries no behaviour.</p>
 */
public enum RenderProfilerCounter {
    STANDARD_GEOMETRY
}

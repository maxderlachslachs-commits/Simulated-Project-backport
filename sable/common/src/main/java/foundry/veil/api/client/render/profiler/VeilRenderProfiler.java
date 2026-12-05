package foundry.veil.api.client.render.profiler;

/**
 * Minimal backport shim for Veil's GPU render profiler.
 *
 * <p>The upstream profiler records timing/draw-call counters around named render sections. None of that
 * instrumentation is required for the single-block render path (Phase-2 S1), so every method is a no-op
 * and {@link #get()} returns a shared no-op instance. The {@code push}/{@code pop} call sites are kept
 * verbatim from the original so the port stays structurally faithful.</p>
 */
public final class VeilRenderProfiler {

    private static final VeilRenderProfiler INSTANCE = new VeilRenderProfiler();

    private VeilRenderProfiler() {
    }

    public static VeilRenderProfiler get() {
        return INSTANCE;
    }

    public void push(final String name, final RenderProfilerCounter counter) {
        // no-op (S1)
    }

    public void pop() {
        // no-op (S1)
    }
}

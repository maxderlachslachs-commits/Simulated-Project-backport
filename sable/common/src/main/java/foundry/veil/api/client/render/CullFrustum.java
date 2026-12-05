package foundry.veil.api.client.render;

/**
 * Minimal backport shim for Veil's {@code CullFrustum}.
 *
 * <p>In the original 1.21.1 code this is a rich frustum-culling abstraction. The single-block sub-level
 * render path (Phase-2 S1) never performs culling: {@code SubLevelRenderDispatcher#updateCulling} is a
 * {@code // TODO} no-op in the upstream source. This shim is therefore a marker type only, just enough
 * for the {@code updateCulling} signature to compile. Real culling (and a faithful wrapper around
 * {@link net.minecraft.client.renderer.culling.Frustum}) is deferred to S2.</p>
 */
public interface CullFrustum {
    // TODO Phase2-S2: wrap net.minecraft.client.renderer.culling.Frustum and expose isVisible(...) for chunked culling.
}

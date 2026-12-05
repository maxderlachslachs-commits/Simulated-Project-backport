package dev.ryanhcode.sable;

/**
 * Backport shim for Sable's client config.
 *
 * <p>Upstream this is backed by NeoForge's {@code ModConfigSpec} (and also hosts render-feature
 * toggles wired to Veil renderers). The {@code common} module has no Forge on its classpath, so —
 * exactly like {@link SableConfig} — the values consumed by ported code are reimplemented as
 * lightweight holders carrying the upstream defaults. Only the slice referenced by ported mixins is
 * present; extend as further client features are ported.</p>
 *
 * <p>TODO Phase2: wire these holders to an on-disk client config (see the matching note in
 * {@link SableConfig}).</p>
 */
public final class SableClientConfig {

    /**
     * The distance back in game-ticks that the snapshot interpolation should operate (upstream default
     * {@code sub_level_snapshot_interpolation_delay_ticks = 1.5}, range 0..100). Consumed by
     * {@code network.client.ClientSableInterpolationState}.
     */
    public static final SableConfig.DoubleValue INTERPOLATION_DELAY = new SableConfig.DoubleValue(1.5);

    /**
     * Added upstream in 2.0.5. Mirrored as stub holders with upstream's defaults so ported code that
     * references them compiles; neither is wired to disk yet (see the TODO above).
     */
    public static final SableConfig.BooleanValue DEBUG_DRAW_LOADED_CHUNKS = new SableConfig.BooleanValue(false);
    public static final SableConfig.BooleanValue ATTEMPT_UDP_NETWORKING = new SableConfig.BooleanValue(true);

    /**
     * The zoom sensitivity for the sub-level camera types (upstream default
     * {@code sub_level_zoom_sensitivity = 0.2}, range 0..100). Consumed by
     * {@code mixin.camera.camera_zoom.MouseHandlerMixin}.
     */
    public static final SableConfig.DoubleValue ZOOM_SENSITIVITY = new SableConfig.DoubleValue(0.2);

    private SableClientConfig() {
    }
}

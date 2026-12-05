package dev.ryanhcode.sable;

/**
 * Backport shim for Sable's server config, added upstream in 2.0.5.
 *
 * <p>Same reasoning as {@link SableConfig}: the {@code common} module has no Forge on its classpath, so the
 * values are lightweight holders carrying upstream's defaults. Wire them to an on-disk config alongside the
 * other two when the config work is done.</p>
 */
public final class SableServerConfig {

    /**
     * How many times the physics simulation is stepped every tick. Higher is much more expensive and more
     * accurate. Upstream default 2, range 1..10.
     */
    public static final SableConfig.IntValue SUB_LEVEL_SUBSTEPS_PER_TICK = new SableConfig.IntValue(2);

    /** Prunes and deletes empty sub-level storage files. Experimental; upstream default off. */
    public static final SableConfig.BooleanValue SUB_LEVEL_STORAGE_PRUNING = new SableConfig.BooleanValue(false);

    private SableServerConfig() {
    }
}

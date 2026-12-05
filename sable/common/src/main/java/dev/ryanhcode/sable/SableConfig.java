package dev.ryanhcode.sable;

/**
 * Backport shim for Sable's config.
 *
 * <p>Upstream this is backed by Forge's {@code net.minecraftforge.common.ForgeConfigSpec}, but the
 * {@code common} module has no Forge on its classpath (Forge types live only in the {@code forge}
 * module). To keep {@code common} compiling and the server core functional, the config values are
 * reimplemented here as lightweight holders carrying the upstream defaults. The call-sites only ever
 * use {@code get()/getAsBoolean()/getAsInt()/getAsDouble()} on these values.</p>
 *
 * <p>TODO Phase2: wire these holders to an actual on-disk config (e.g. via a platform abstraction or
 * a Forge {@code ModConfigSpec} registered in the forge module) so values can be configured again.</p>
 */
public final class SableConfig {

    public static final BooleanValue SUB_LEVEL_SPLITTING = new BooleanValue(true);
    public static final IntValue SUB_LEVEL_SPLITTING_HEATMAP_STEPS_PER_TICK = new IntValue(200);
    public static final DoubleValue SUB_LEVEL_TRACKING_RANGE = new DoubleValue(320.0);
    public static final DoubleValue SUB_LEVEL_REMOVE_MIN = new DoubleValue(-10_000);
    public static final DoubleValue SUB_LEVEL_REMOVE_MAX = new DoubleValue(100_000);
    public static final DoubleValue VELOCITY_RETAINED_ON_LOAD = new DoubleValue(0.9);
    public static final DoubleValue SUB_LEVEL_PUNCH_STRENGTH_MULTIPLIER = new DoubleValue(2.1);
    public static final DoubleValue SUB_LEVEL_PUNCH_DOWNWARD_STRENGTH_MULTIPLIER = new DoubleValue(0.175);
    public static final IntValue SUB_LEVEL_PUNCH_COOLDOWN_TICKS = new IntValue(3);
    public static final BooleanValue DISABLE_UDP_PIPELINE = new BooleanValue(false);
    public static final BooleanValue ATTEMPT_UDP_NETWORKING = new BooleanValue(true);

    // Added upstream in 2.0.5; mirrored here as stub holders with upstream's defaults.
    public static final BooleanValue SUB_LEVELS_WITH_PLAYERS_CANNOT_UNLOAD = new BooleanValue(true);
    public static final BooleanValue SUB_LEVEL_SAVING_LOG_MESSAGE = new BooleanValue(true);
    public static final BooleanValue VERBOSE_SERIALIZATION_LOGGING = new BooleanValue(false);

    private SableConfig() {
    }

    /** A configurable boolean value. Mirrors the slice of {@code ForgeConfigSpec.BooleanValue} used by Sable. */
    public static final class BooleanValue {
        private volatile boolean value;

        public BooleanValue(final boolean defaultValue) {
            this.value = defaultValue;
        }

        public boolean get() {
            return this.value;
        }

        public boolean getAsBoolean() {
            return this.value;
        }

        public void set(final boolean value) {
            this.value = value;
        }
    }

    /** A configurable int value. Mirrors the slice of {@code ForgeConfigSpec.IntValue} used by Sable. */
    public static final class IntValue {
        private volatile int value;

        public IntValue(final int defaultValue) {
            this.value = defaultValue;
        }

        public int get() {
            return this.value;
        }

        public int getAsInt() {
            return this.value;
        }

        public void set(final int value) {
            this.value = value;
        }
    }

    /** A configurable double value. Mirrors the slice of {@code ForgeConfigSpec.DoubleValue} used by Sable. */
    public static final class DoubleValue {
        private volatile double value;

        public DoubleValue(final double defaultValue) {
            this.value = defaultValue;
        }

        public double get() {
            return this.value;
        }

        public double getAsDouble() {
            return this.value;
        }

        public void set(final double value) {
            this.value = value;
        }
    }
}

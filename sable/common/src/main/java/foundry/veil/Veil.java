package foundry.veil;

import foundry.veil.api.compat.IrisCompat;

/**
 * Minimal backport shim for Veil's root {@code Veil} class.
 *
 * <p>Aeronautics only consults the Iris check (shader-pack detection gating for item glow render
 * types). On Forge 1.20.1 Iris is Oculus; {@link IrisCompat} probes it reflectively, so without
 * Oculus this reports {@code false} and callers take the plain-render branch.</p>
 */
public final class Veil {

    /**
     * Whether the Iris (Oculus on Forge) shader mod is present. Deliberately not a compile-time
     * constant, so callers read the detected value instead of having {@code false} inlined.
     */
    public static final boolean IRIS = IrisCompat.isLoaded();

    private Veil() {
    }

    /**
     * Method form of {@link #IRIS}, which current Aeronautics calls. Without it, Aeronautics builds
     * that call {@code Veil.iris()} die with NoSuchMethodError the first time the physics staff is
     * rendered, e.g. in the creative tab.
     */
    public static boolean iris() {
        return IRIS;
    }
}

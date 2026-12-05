package foundry.veil.api.compat;

/**
 * Minimal backport shim for Veil's Sodium compatibility probe.
 *
 * <p>The original 1.21.1 code consults {@code foundry.veil.api.compat.SodiumCompat#isLoaded()} to pick
 * between the vanilla and Sodium-reacharound sub-level renderers. On Forge 1.20.1 the single-block path
 * (Phase-2 S1) only ever needs the vanilla branch, so this always reports {@code false}. The full Veil
 * compat API is not ported.</p>
 */
public final class SodiumCompat {

    private SodiumCompat() {
    }

    public static boolean isLoaded() {
        // S1: vanilla renderer only; Sodium reach-around is S2 territory.
        return false;
    }
}

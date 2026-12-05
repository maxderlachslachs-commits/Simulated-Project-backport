package foundry.veil.api.client.color;

/**
 * Minimal backport shim for Veil's read-only color view (JOML-style {@code c} interface).
 *
 * <p>Mirrors only the members the Aeronautics call sites use: packed accessors for GUI fills and
 * Create outliner tinting, plus {@link #darken(float, Color)} for the creative-tab title styling.</p>
 */
public interface Colorc {

    /**
     * @return the red component as an int in {@code [0, 255]}
     */
    int getRed();

    /**
     * @return the green component as an int in {@code [0, 255]}
     */
    int getGreen();

    /**
     * @return the blue component as an int in {@code [0, 255]}
     */
    int getBlue();

    /**
     * @return this color packed as {@code 0xAARRGGBB}
     */
    int argb();

    /**
     * @return this color packed as {@code 0x00RRGGBB} (alpha dropped)
     */
    int rgb();

    /**
     * Stores a darkened copy of this color (RGB scaled by {@code 1 - amount}, alpha kept) into
     * {@code store} and returns it.
     */
    Color darken(float amount, Color store);
}

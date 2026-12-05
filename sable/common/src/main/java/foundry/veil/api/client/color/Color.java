package foundry.veil.api.client.color;

import com.mojang.serialization.Codec;
import net.minecraft.util.Mth;

/**
 * Minimal backport shim for Veil's mutable {@code Color} value holder.
 *
 * <p>A plain float-component (0..1) RGBA holder — no color spaces, no themes, no unpooled variants.
 * Only the constructors and accessors the Aeronautics call sites use are mirrored.</p>
 */
public class Color implements Colorc {

    /**
     * Raw {@code 0xAARRGGBB} int codec; consumers xmap this into a {@link Colorc} codec themselves.
     */
    public static final Codec<Integer> ARGB_INT_CODEC = Codec.INT;

    private float red;
    private float green;
    private float blue;
    private float alpha;

    /**
     * Creates an opaque white color.
     */
    public Color() {
        this(1.0f, 1.0f, 1.0f, 1.0f);
    }

    /**
     * Creates a fully-opaque color from a packed {@code 0xRRGGBB} int.
     */
    public Color(final int rgb) {
        this(rgb, false);
    }

    /**
     * Creates a color from a packed int, reading the top byte as alpha when {@code hasAlpha}.
     */
    public Color(final int color, final boolean hasAlpha) {
        this((color >> 16 & 0xFF) / 255.0f,
                (color >> 8 & 0xFF) / 255.0f,
                (color & 0xFF) / 255.0f,
                hasAlpha ? (color >>> 24) / 255.0f : 1.0f);
    }

    public Color(final float red, final float green, final float blue, final float alpha) {
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.alpha = alpha;
    }

    public Color set(final float red, final float green, final float blue, final float alpha) {
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.alpha = alpha;
        return this;
    }

    @Override
    public int getRed() {
        return Mth.clamp((int) (this.red * 255.0f + 0.5f), 0, 255);
    }

    @Override
    public int getGreen() {
        return Mth.clamp((int) (this.green * 255.0f + 0.5f), 0, 255);
    }

    @Override
    public int getBlue() {
        return Mth.clamp((int) (this.blue * 255.0f + 0.5f), 0, 255);
    }

    @Override
    public int argb() {
        final int alpha = Mth.clamp((int) (this.alpha * 255.0f + 0.5f), 0, 255);
        return alpha << 24 | this.getRed() << 16 | this.getGreen() << 8 | this.getBlue();
    }

    @Override
    public int rgb() {
        return this.getRed() << 16 | this.getGreen() << 8 | this.getBlue();
    }

    @Override
    public Color darken(final float amount, final Color store) {
        return store.set(this.red * (1.0f - amount), this.green * (1.0f - amount), this.blue * (1.0f - amount), this.alpha);
    }
}

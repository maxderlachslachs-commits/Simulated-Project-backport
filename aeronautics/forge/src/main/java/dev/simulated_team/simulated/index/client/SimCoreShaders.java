package dev.simulated_team.simulated.index.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.simulated_team.simulated.Simulated;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.client.event.RegisterShadersEvent;
import org.jetbrains.annotations.Nullable;

/**
 * 1.20.1: vanilla core-shader ports of Simulated's Veil (pinwheel) programs, same scheme as
 * {@code AeroCoreShaders} and {@code DiagramOutlineShader} — the shimmed Veil backend never loads
 * pinwheel programs, so each one is ported to {@code assets/simulated/shaders/core/...} and
 * registered here through Forge's {@link RegisterShadersEvent} (fires on startup and on every
 * resource reload).
 *
 * <p>Failures are logged rather than fatal; a {@code null} accessor means the caller must keep its
 * vanilla fallback.</p>
 */
public final class SimCoreShaders {

    @Nullable
    private static ShaderInstance laser;

    @Nullable
    private static ShaderInstance lens;

    @Nullable
    private static ShaderInstance diode;

    private SimCoreShaders() {
    }

    /** Invoked on the mod bus from {@code SimNeoForgeClientEvents.ModBusEvents}. */
    public static void register(final RegisterShadersEvent event) {
        // Upstream pinwheel/shaders/program/laser/laser.* — the laser beam. It samples no texture at
        // all: UV0 carries taper data, not texture coordinates. That is why the vanilla
        // position_tex_color fallback this replaces rendered garbage — it ran
        // texture(Sampler0, texCoord0) against whatever texture happened to be bound (the render type
        // sets none, matching upstream) and then discarded every fragment under alpha 0.1, which is
        // what broke the beam into mismatched stripes.
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), "simulated:laser/laser", DefaultVertexFormat.POSITION_TEX_COLOR),
                    loaded -> laser = loaded);
        } catch (final Exception e) {
            laser = null;
            Simulated.LOGGER.error("[VEIL-PORT] Failed to load the laser core shader — laser beams fall back to vanilla position_tex_color", e);
        }

        // Upstream pinwheel/shaders/program/laser_pointer/lens.* — the laser pointer's lens. The texture's
        // red channel is a lightness ramp: below 0.5 the vertex colour is mixed toward a dark tone, above
        // it toward a light one. The vanilla cutout fallback has no such step, so without this the lens
        // renders as the flat atlas texture and loses its gradient entirely.
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), "simulated:laser_pointer/lens", DefaultVertexFormat.BLOCK),
                    loaded -> lens = loaded);
        } catch (final Exception e) {
            lens = null;
            Simulated.LOGGER.error("[VEIL-PORT] Failed to load the lens core shader — the laser pointer lens falls back to vanilla cutout", e);
        }

        // Upstream pinwheel/shaders/program/redstone_accumulator/diode.* — the redstone accumulator's
        // diode. Its vertex alpha carries the lit amount, not transparency, and the shader blends between
        // the two halves of a 32x16 sprite with it. Under the vanilla cutout fallback that alpha is taken
        // literally and cut at 0.1, so a dim diode disappears instead of fading toward its unlit half.
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), "simulated:redstone_accumulator/diode", DefaultVertexFormat.BLOCK),
                    loaded -> diode = loaded);
        } catch (final Exception e) {
            diode = null;
            Simulated.LOGGER.error("[VEIL-PORT] Failed to load the diode core shader — the redstone accumulator falls back to vanilla cutout", e);
        }
    }

    /** The laser beam shader (POSITION_TEX_COLOR format), or {@code null} when it failed to compile. */
    @Nullable
    public static ShaderInstance laser() {
        return laser;
    }

    /** The laser pointer lens shader (BLOCK format), or {@code null} when it failed to compile. */
    @Nullable
    public static ShaderInstance lens() {
        return lens;
    }

    /** The redstone accumulator diode shader (BLOCK format), or {@code null} when it failed to compile. */
    @Nullable
    public static ShaderInstance diode() {
        return diode;
    }
}

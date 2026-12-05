package dev.ryanhcode.sable.render.dynamic_shade;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import org.jetbrains.annotations.Nullable;

/**
 * Loader-neutral holder for Sable's custom chunk core shaders used to draw sub-levels with dynamic
 * directional shading. The {@code ShaderInstance}s are populated by the platform's shader-registration hook
 * (on Forge: {@code SableForgeClientEvents.onRegisterShaders} via {@code RegisterShadersEvent}) once the
 * {@code assets/sable/shaders/core/sable_chunk_*} programs have loaded, and are re-populated on every resource
 * reload. The {@link dev.ryanhcode.sable.sublevel.render.dispatcher.VanillaSubLevelRenderDispatcher} reads
 * them per render layer to bind the matching program before drawing sub-level geometry.
 *
 * <p>Fields are {@code volatile} because registration runs during resource reload while draws happen on the
 * render thread; a {@code null} field simply means "not loaded yet" and the dispatcher falls back to the
 * vanilla chunk shader (no dynamic shading) for that frame.</p>
 */
public final class SableChunkShaders {

    public static volatile ShaderInstance SOLID;
    public static volatile ShaderInstance CUTOUT;
    public static volatile ShaderInstance CUTOUT_MIPPED;
    public static volatile ShaderInstance TRANSLUCENT;

    private SableChunkShaders() {
    }

    /**
     * @return the custom Sable chunk shader matching the given vanilla chunk render layer, or {@code null} if
     * the layer is not a chunk layer or its shader has not loaded yet.
     */
    public static @Nullable ShaderInstance forLayer(final RenderType layer) {
        if (layer == RenderType.solid()) {
            return SOLID;
        }
        if (layer == RenderType.cutout()) {
            return CUTOUT;
        }
        if (layer == RenderType.cutoutMipped()) {
            return CUTOUT_MIPPED;
        }
        if (layer == RenderType.translucent()) {
            return TRANSLUCENT;
        }
        if (layer == RenderType.tripwire()) {
            // Tripwire is a translucent-like layer; sub-levels rarely contain it — reuse the translucent shader.
            return TRANSLUCENT;
        }
        return null;
    }
}

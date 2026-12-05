package foundry.veil.api.client.render;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/**
 * Minimal backport shim for Veil's bridge between Veil shaders and vanilla render types.
 *
 * <p>Real Veil returns a shard that binds the data-driven Veil shader by name. The shim has no
 * Veil shader compiler, so the shard binds a caller-supplied <b>vanilla fallback shader</b>
 * instead — the render type keeps its geometry, texture and lightmap, it just loses the custom
 * shader effect. Call sites pick a fallback whose vertex format matches the render type; the
 * 1-arg overload defaults to the position-color shader, which never returns {@code null} (an
 * empty {@code ShaderStateShard} would crash {@code drawWithShader}).</p>
 *
 * <p>TODO 1.20.1 Veil-render deferred: bind real Veil shaders once a shader pipeline exists.</p>
 */
public final class VeilRenderBridge {

    private VeilRenderBridge() {
    }

    public static RenderStateShard.ShaderStateShard shaderState(final ResourceLocation shader) {
        return shaderState(shader, GameRenderer::getPositionColorShader);
    }

    /**
     * @param shader   the Veil shader the render type wants (recorded for the eventual real port)
     * @param fallback the vanilla shader to actually bind on 1.20.1 — match its vertex format to
     *                 the render type's format
     */
    public static RenderStateShard.ShaderStateShard shaderState(final ResourceLocation shader, final Supplier<ShaderInstance> fallback) {
        return new RenderStateShard.ShaderStateShard(fallback);
    }
}

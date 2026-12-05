package dev.simulated_team.simulated.content.entities.diagram.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.simulated_team.simulated.Simulated;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterShadersEvent;
import org.jetbrains.annotations.Nullable;

/**
 * 1.20.1: plain core-shader replacement for the diagram's Veil post pipeline
 * ({@code assets/simulated/pinwheel/post/diagram.json} upstream — a single {@code veil:blit} stage
 * running {@code contraption_diagram/outline_diagram} from the {@code simulated:diagram} framebuffer
 * into {@code simulated:diagram_final}). The shimmed Veil backend never loads post pipelines, so the
 * same fragment program is ported to {@code assets/simulated/shaders/core/diagram/outline_diagram}
 * and driven manually here: bind the target {@link AdvancedFbo}, feed the source color + depth
 * attachments and the palette/dither effect textures as named samplers, and draw one fullscreen quad.
 *
 * <p>Registered through Forge's {@link RegisterShadersEvent} (same scheme as sable's dynamic-shade
 * chunk shaders); if registration or compilation fails the shader stays {@code null} and
 * {@link #blit} reports {@code false} so callers can fall back to a raw framebuffer blit.</p>
 */
public final class DiagramOutlineShader {

    /** Same effect textures the upstream Veil program declares; the .mcmeta blur/clamp flags apply. */
    private static final ResourceLocation PALETTE_TEXTURE = Simulated.path("textures/effects/diagram_palette.png");
    private static final ResourceLocation DITHER_TEXTURE = Simulated.path("textures/effects/dither.png");

    @Nullable
    private static ShaderInstance shader;

    private DiagramOutlineShader() {
    }

    /**
     * Registers the outline core shader. Invoked on the mod bus from
     * {@code SimNeoForgeClientEvents.ModBusEvents} (fires on startup and on every resource reload).
     * Failures are logged instead of crashing the client — the diagram then shows the raw render.
     */
    public static void register(final RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), "simulated:diagram/outline_diagram", DefaultVertexFormat.POSITION),
                    loaded -> shader = loaded);
        } catch (final Exception e) {
            shader = null;
            Simulated.LOGGER.error("[DIAGRAM] Failed to load the diagram outline core shader — contraption diagrams will show the raw render", e);
        }
    }

    /**
     * Runs the blueprint post pass: palette-dither + depth-edge outlines from {@code source} (which
     * must carry a depth texture attachment) into {@code target}, overwriting every texel exactly like
     * the upstream {@code veil:blit} stage. Leaves the main render target rebound, mirroring
     * {@link AdvancedFbo#blitTo}.
     *
     * @param inWidth       framebuffer width in texels (upstream {@code InSize.x})
     * @param inHeight      framebuffer height in texels (upstream {@code InSize.y})
     * @param paletteOffset V coordinate selecting the palette row (0.25 diagram page, 0.75 sticky note)
     * @param fadeScale     scale of the SDF vignette fade box
     * @param lineColor     packed RGB of depth-edge outlines lit from the light side
     * @param lineShadowColor packed RGB of depth-edge outlines on the shadow side
     * @return {@code false} when the shader is unavailable and the caller should raw-blit instead
     */
    public static boolean blit(final AdvancedFbo source, final AdvancedFbo target,
                               final float inWidth, final float inHeight,
                               final float paletteOffset, final float fadeScale,
                               final int lineColor, final int lineShadowColor) {
        final ShaderInstance outlineShader = shader;
        if (outlineShader == null || source.getDepthTextureAttachment() == null) {
            return false;
        }

        final Minecraft minecraft = Minecraft.getInstance();
        final AbstractTexture palette = minecraft.getTextureManager().getTexture(PALETTE_TEXTURE);
        final AbstractTexture dither = minecraft.getTextureManager().getTexture(DITHER_TEXTURE);

        target.bind(true);

        // veil:blit semantics: no blending, every texel (including alpha) is written by the shader.
        // Depth test off — the target has no depth attachment. Both states match what the preceding
        // sub-level pass leaves behind, so nothing needs restoring afterwards.
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();

        // Named samplers, set directly on the instance (the RenderSystem Sampler0..11 slots only feed
        // samplers literally named "SamplerN"; ShaderInstance#apply binds whatever is registered here).
        outlineShader.setSampler("DiffuseSampler0", source.getColorTextureAttachment(0).getId());
        outlineShader.setSampler("DiffuseDepthSampler", source.getDepthTextureAttachment().getId());
        outlineShader.setSampler("Palette", palette.getId());
        outlineShader.setSampler("Dither", dither.getId());

        // Same uniform block DiagramScreen#draw fed the Veil pipeline upstream.
        outlineShader.safeGetUniform("InSize").set(inWidth, inHeight);
        outlineShader.safeGetUniform("LineColor").set(
                ((lineColor >> 16) & 0xFF) / 255.0f, ((lineColor >> 8) & 0xFF) / 255.0f, (lineColor & 0xFF) / 255.0f, 1.0f);
        outlineShader.safeGetUniform("LineShadowColor").set(
                ((lineShadowColor >> 16) & 0xFF) / 255.0f, ((lineShadowColor >> 8) & 0xFF) / 255.0f, (lineShadowColor & 0xFF) / 255.0f, 1.0f);
        outlineShader.safeGetUniform("PaletteOffset").set(paletteOffset);
        outlineShader.safeGetUniform("FadeScale").set(fadeScale);

        // Fullscreen quad in NDC; the vertex shader derives texCoord from Position (equivalent to the
        // attribute-less fullscreen triangle the Veil blit stage draws).
        final BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        builder.vertex(-1.0, -1.0, 0.0).endVertex();
        builder.vertex(1.0, -1.0, 0.0).endVertex();
        builder.vertex(1.0, 1.0, 0.0).endVertex();
        builder.vertex(-1.0, 1.0, 0.0).endVertex();
        final BufferBuilder.RenderedBuffer rendered = builder.end();

        outlineShader.apply();
        BufferUploader.draw(rendered);
        outlineShader.clear();

        AdvancedFbo.unbind();
        return true;
    }
}

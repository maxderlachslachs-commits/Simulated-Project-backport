package dev.simulated_team.simulated.index;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.simibubi.create.foundation.render.RenderTypes;
import dev.simulated_team.simulated.Simulated;
import foundry.veil.api.client.render.VeilRenderBridge;
import net.minecraft.Util;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.resources.ResourceLocation;
import java.util.function.Function;

public final class SimRenderTypes extends RenderType {

    private static final RenderType STAFF_OVERLAY = create(
            Simulated.MOD_ID + ":staff_overlay/staff_overlay",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.TRIANGLE_STRIP,
            TRANSIENT_BUFFER_SIZE,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(VeilRenderBridge.shaderState(Simulated.path("staff_overlay/staff_overlay"), GameRenderer::getPositionColorShader)) // TODO 1.20.1 Veil-render deferred: vanilla fallback shader
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                    .setCullState(CULL)
                    .createCompositeState(false)
    );
    private static final RenderType LASER = create(
            Simulated.MOD_ID + ":laser",
            DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS,
            TRANSIENT_BUFFER_SIZE,
            false,
            true,
            RenderType.CompositeState.builder()
                    // 1.20.1: binds the core-shader port of the Veil laser program
                    // (SimCoreShaders.laser, registered through RegisterShadersEvent). The vanilla
                    // position_tex_color fallback below is only for a failed compile / reload race —
                    // it is NOT a working substitute: this render type deliberately sets no texture
                    // (matching upstream) because the real shader never samples one, so the vanilla
                    // path samples whatever is left in Sampler0 and discards most of the beam.
                    .setShaderState(VeilRenderBridge.shaderState(Simulated.path("laser/laser"), () -> {
                        final net.minecraft.client.renderer.ShaderInstance laser = dev.simulated_team.simulated.index.client.SimCoreShaders.laser();
                        return laser != null ? laser : GameRenderer.getPositionTexColorShader();
                    }))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .createCompositeState(false)
    );
    private static final RenderType LENS = create(
            Simulated.MOD_ID + ":laser_pointer_lens",
            DefaultVertexFormat.BLOCK,
            VertexFormat.Mode.QUADS,
            TRANSIENT_BUFFER_SIZE,
            true,
            true,
            RenderType.CompositeState.builder()
                    .setLightmapState(LIGHTMAP)
                    .setTextureState(BLOCK_SHEET_MIPPED)
                    // 1.20.1: binds the core-shader port of the Veil lens program (SimCoreShaders.lens,
                    // registered through RegisterShadersEvent). BLOCK_SHEET_MIPPED above is what puts the
                    // block atlas in shader texture 0, which the ported shader reads as Sampler0 in place
                    // of upstream's Veil-bound "TextureSheet"; LIGHTMAP supplies Sampler2. The vanilla
                    // cutout fallback is for a failed compile only — it has no lightness ramp, so the lens
                    // renders flat under it. (A duplicate .setShaderState(RENDERTYPE_CUTOUT_SHADER) used to
                    // sit above; it was always overwritten by this one and is removed.)
                    .setShaderState(VeilRenderBridge.shaderState(Simulated.path("laser_pointer/lens"), () -> {
                        final net.minecraft.client.renderer.ShaderInstance lens = dev.simulated_team.simulated.index.client.SimCoreShaders.lens();
                        return lens != null ? lens : GameRenderer.getRendertypeCutoutShader();
                    }))
                    .createCompositeState(true));

    // 1.20.1: VertexFormat.builder() does not exist; formats are built from an ImmutableMap of
    // DefaultVertexFormat elements. Same element list/order as DefaultVertexFormat.BLOCK, so the
    // vanilla rendertype_solid fallback shader stays attribute-compatible.
    private static final VertexFormat SPRING_FORMAT = new VertexFormat(ImmutableMap.<String, VertexFormatElement>builder()
            .put("Position", DefaultVertexFormat.ELEMENT_POSITION)
            .put("Stress", DefaultVertexFormat.ELEMENT_COLOR)
            .put("UV0", DefaultVertexFormat.ELEMENT_UV0)
            .put("UV2", DefaultVertexFormat.ELEMENT_UV2)
            .put("Normal", DefaultVertexFormat.ELEMENT_NORMAL)
            .put("Padding", DefaultVertexFormat.ELEMENT_PADDING)
            .build());

    private static final RenderType LOCK = create(
            Simulated.MOD_ID + ":lock",
            DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
            VertexFormat.Mode.QUADS,
            TRANSIENT_BUFFER_SIZE,
            true,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                    .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setTextureState(new RenderStateShard.TextureStateShard(Simulated.path("textures/gui/lock.png"), false, false))
                    .createCompositeState(true));

    private static final RenderType ROPE = create(
            Simulated.MOD_ID + ":rope",
            DefaultVertexFormat.BLOCK,
            VertexFormat.Mode.QUADS,
            TRANSIENT_BUFFER_SIZE,
            true,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(VeilRenderBridge.shaderState(Simulated.path("rope/rope"), GameRenderer::getRendertypeCutoutShader)) // TODO 1.20.1 Veil-render deferred: vanilla fallback shader
                    .setTextureState(new RenderStateShard.TextureStateShard(Simulated.path("textures/block/rope_particle.png"), false, false))
                    .setLightmapState(LIGHTMAP)
                    .setCullState(CULL)
                    .createCompositeState(false));

    private static final Function<ResourceLocation, RenderType> SPRING = Util.memoize((ResourceLocation texture) -> {
        CompositeState state = RenderType.CompositeState.builder()
                .setShaderState(VeilRenderBridge.shaderState(Simulated.path("spring/spring"), GameRenderer::getRendertypeSolidShader)) // TODO 1.20.1 Veil-render deferred: vanilla fallback shader
                .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
                .setTransparencyState(NO_TRANSPARENCY)
                .setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY)
                .createCompositeState(true);
        return create("spring", SPRING_FORMAT, VertexFormat.Mode.QUADS, TRANSIENT_BUFFER_SIZE, true, false, state);
    });

    private SimRenderTypes(final String name, final VertexFormat format, final VertexFormat.Mode mode, final int bufferSize, final boolean affectsCrumbling, final boolean sortOnUpload,
                           final Runnable setupState, final Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    public static RenderType staffOverlay() {
        return STAFF_OVERLAY;
    }

    public static RenderType laser() {
        return LASER;
    }

    public static RenderType lens() {
        return LENS;
    }

    public static RenderType lock() {
        return LOCK;
    }

    public static RenderType rope() {
        return ROPE;
    }

    public static RenderType itemGlowingSolid(boolean shadersActive) {
        return shadersActive ? Sheets.solidBlockSheet() : RenderTypes.itemGlowingSolid();
    }

    public static RenderType itemGlowingTranslucent(boolean shadersActive) {
        return shadersActive ? Sheets.translucentCullBlockSheet() : RenderTypes.itemGlowingTranslucent();
    }

    public static RenderType spring(final ResourceLocation texture) {
        return SPRING.apply(texture);
    }
}

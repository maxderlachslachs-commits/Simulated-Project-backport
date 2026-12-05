package dev.ryanhcode.sable.mixin.sublevel_render.water_occlusion;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.SableClient;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drives the water-occlusion close/far depth pre-pass and the translucent-shader hookup.
 *
 * <p>1.20.1 backport of upstream {@code sublevel_render/impl/vanilla/water_occlusion/LevelRendererMixin}
 * (relocated because the backport keeps the vanilla render impl directly under {@code sublevel_render}).
 * javap-verified adaptations:</p>
 * <ul>
 *   <li>{@code renderLevel} on 1.20.1 is {@code (PoseStack, float, long, boolean, Camera, GameRenderer,
 *       LightTexture, Matrix4f)} — all parameters declared. The {@code crumblingBufferSource()} anchor
 *       translates verbatim: the 1.20.1 body has exactly 3 invokes and ordinal 2 (shift AFTER) lands
 *       right after {@code this.renderBuffers.crumblingBufferSource()} (before its {@code endBatch()})
 *       and immediately before the {@code transparencyChain} branch / translucent chunk layer — the same
 *       "just before translucent" point as upstream, and safely before the fabulous
 *       {@code translucentTarget} bind.</li>
 *   <li>Upstream passes {@code RenderSystem.getModelViewMatrix()/getProjectionMatrix()}; on 1.20.1 the
 *       chunk-layer matrices are instead {@code poseStack.last().pose()} (camera rotation) and the
 *       {@code projectionMatrix} argument — the exact matrices {@code renderChunkLayer} uses, so the
 *       depth pre-pass matches the translucent geometry's clip space (same convention as the proven
 *       {@code sublevel_render.LevelRendererMixin}).</li>
 *   <li>1.21 {@code renderSectionLayer} is 1.20.1 {@code renderChunkLayer(RenderType, PoseStack, double,
 *       double, double, Matrix4f)}; it contains exactly one {@code ShaderInstance.apply()V} invoke, whose
 *       value is {@code RenderSystem.getShader()} — recomputed here rather than captured, see the
 *       injector's own note.</li>
 * </ul>
 */
// priority 1002 (upstream uses the same value on its own sodium impl mixin): Mixin REFUSES to inject into a
// method that another mixin of EQUAL-or-higher priority has merged via @Overwrite, and it fails the whole
// mixin class rather than just that injector — with Embeddium installed the default priority 1000 produced
// "InvalidInjectionException ... cannot inject into m_172993_ merged by sodium ... WorldRendererMixin", which
// also took down the perfectly healthy renderLevel injector below. Outranking sodium turns that hard failure
// into an ordinary "no injection point found", which require = 0 then absorbs silently.
@Mixin(value = LevelRenderer.class, priority = 1002)
public class LevelRendererMixin {

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderBuffers;crumblingBufferSource()Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;", ordinal = 2, shift = At.Shift.AFTER), require = 1)
    public void sable$preRenderSectionLayers(final PoseStack poseStack, final float partialTick, final long finishNanoTime, final boolean renderBlockOutline, final Camera camera, final GameRenderer gameRenderer, final LightTexture lightTexture, final Matrix4f projectionMatrix, final CallbackInfo ci) {
        SableClient.WATER_OCCLUSION_RENDERER.preRenderTranslucent(poseStack.last().pose(), projectionMatrix);
    }

    // 1.20.1: the shader is RECOMPUTED via RenderSystem.getShader() instead of captured with @Local.
    // Vanilla's renderChunkLayer stores exactly `RenderSystem.getShader()` in the local that upstream
    // captures, so this is value-identical — but it does not depend on the target's local-variable
    // layout. Chunk-rendering replacements (Embeddium/Sodium and friends) @Overwrite this method with a
    // body that just forwards to SodiumWorldRenderer#drawChunkLayer: the ShaderInstance local vanishes,
    // MixinExtras cannot bind the @Local, and the merged handler keeps an `aload` of a slot the target
    // no longer has => VerifyError "Bad local variable type" at class load (crash on startup with
    // Embeddium installed). Same rule as the MouseHandler fix: never capture locals from hot vanilla
    // methods when the value can be recomputed.
    //
    // require = 0 (deliberate, against sable-forge's usual defaultRequire:1 policy): under those same
    // renderer replacements the overwritten body contains no ShaderInstance#apply() at all, so "zero
    // injections" is a legitimate outcome, not a dead injector. Water occlusion cannot work there
    // regardless — Sodium draws chunks with its own shaders, never the vanilla translucent one — and the
    // feature ships toggled off on 1.20.1 anyway (see SableWaterOcclusionPreProcessor). The sub-level
    // geometry hooks in sublevel_render.LevelRendererMixin inject at TAIL and survive the overwrite.
    @Inject(method = "renderChunkLayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ShaderInstance;apply()V", shift = At.Shift.BEFORE), require = 0)
    private void sable$onRenderSectionLayer(final RenderType renderType, final PoseStack poseStack, final double camX, final double camY, final double camZ, final Matrix4f projectionMatrix, final CallbackInfo ci) {
        if (renderType == RenderType.translucent()) {
            final ShaderInstance shader = com.mojang.blaze3d.systems.RenderSystem.getShader();
            if (shader != null) {
                SableClient.WATER_OCCLUSION_RENDERER.setupTranslucentShader(shader);
            }
        }
    }

}

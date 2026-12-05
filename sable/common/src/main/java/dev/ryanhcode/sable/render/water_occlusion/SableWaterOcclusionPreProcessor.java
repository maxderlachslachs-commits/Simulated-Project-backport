package dev.ryanhcode.sable.render.water_occlusion;

/**
 * Shared uniform/sampler names for the water-occlusion translucent-shader hookup.
 *
 * <p><strong>1.20.1 backport note:</strong> upstream (1.21 + Veil 4) this class implements Veil's
 * {@code ShaderPreProcessor} and injects the two depth samplers, the {@code ScreenSize} uniform, the
 * enable uniform, and a depth-window {@code discard} into {@code rendertype_translucent.fsh} at shader
 * load time via the GLSL processor. The backport's Veil shim has no shader-preprocessing pipeline
 * (only net/registry), so runtime GLSL injection is impossible on Forge 1.20.1; what remains here are
 * the constants shared with {@link WaterOcclusionRenderer#setupTranslucentShader}. Against the vanilla
 * translucent shader, {@code ShaderInstance#getUniform} returns {@code null} for
 * {@link #ENABLE_UNIFORM}, and every use in {@link WaterOcclusionRenderer} is null-guarded, so the
 * shader hookup degrades to a no-op instead of breaking. The 1.20.1 path to full visual parity is a
 * core-shader override of {@code minecraft:rendertype_translucent} declaring these uniforms/samplers
 * (same technique as the {@code sable_chunk_*} shaders); deferred with the feature toggle off — see
 * {@link WaterOcclusionRenderer#setIsEnabled(boolean)}.</p>
 */
public final class SableWaterOcclusionPreProcessor {
    public static final String CLOSE_SAMPLER_NAME = "SableCloseSampler";
    public static final String FAR_SAMPLER_NAME = "SableFarSampler";
    public static final String ENABLE_UNIFORM = "SableWaterOcclusionEnabled";

    private SableWaterOcclusionPreProcessor() {
    }
}

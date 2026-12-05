package dev.eriksonn.aeronautics.mixin.render.sodium;

// TODO 1.20.1 Veil-render deferred: this mixin targeted Sodium 0.6 (net.caffeinemc.mods.sodium,
// the 1.21 NeoForge package layout) to bind the levitite Veil shader around drawChunkLayer. On
// Forge 1.20.1 neither those Sodium classes nor the Veil shader pipeline (VeilRenderSystem.setShader
// / ShaderProgram / VeilRenderBridge) exist, and the levitite shader path is disabled
// (LevititeShaderManager.isEnabled() == false), so the whole class is neutralized. UNREGISTERED from
// aeronautics.mixins.json ("render.sodium.SodiumWorldRendererMixin"); restore alongside the Veil
// render backend + an Embeddium/Rubidium port of the hook.
//
// Original (1.21 / NeoForge):
// @Mixin(value = SodiumWorldRenderer.class, priority = 990)
// public class SodiumWorldRendererMixin {
//     @Inject(method = "drawChunkLayer", at = @At("HEAD"))
//     public void aeronautics$setupLevititeShaders(RenderType renderType, ChunkRenderMatrices matrices, double x, double y, double z, CallbackInfo ci) {
//         if (renderType == AeroRenderTypes.levitite()) {
//             ShaderProgram shader = VeilRenderSystem.setShader(AeroRenderTypes.LEVITITE_SHADER);
//             if (shader == null) return;
//             ShaderUniform time = shader.getUniform("time");
//             if (time != null) {
//                 long ticks = Minecraft.getInstance().level.getGameTime() % 100000;
//                 time.setFloat(ticks + Minecraft.getInstance().getFrameTime());
//             }
//             LevititeShaderManager.prepareShaderForWorld(VeilRenderBridge.toShaderInstance(shader), x, y, z);
//         }
//     }
//     @Inject(method = "drawChunkLayer", at = @At("TAIL"))
//     public void aeronautics$cleanupLevititeShaders(...) { /* reset shader for world */ }
// }
public class SodiumWorldRendererMixin {
}

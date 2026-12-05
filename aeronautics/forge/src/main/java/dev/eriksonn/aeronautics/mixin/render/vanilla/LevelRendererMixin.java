package dev.eriksonn.aeronautics.mixin.render.vanilla;

// TODO 1.20.1 Veil-render deferred: this mixin hooked LevelRenderer#renderSectionLayer (a 1.21-only
// method; 1.20.1 has renderChunkLayer with a different signature and no flag1 local) to bind the
// levitite Veil shader for the custom levitite chunk layers. On the shim those layers are never
// registered as chunk render types (onVeilRegisterBlockLayers is deferred) and
// the class is neutralized. UNREGISTERED from aeronautics.mixins.json
// ("render.vanilla.LevelRendererMixin"); restore alongside the Veil render backend with a
// renderChunkLayer-based port. NOTE (core-shader port): the time + prepareShaderForWorld feed
// this mixin performed now runs once per frame in LevititeShaderManager.feedCoreShader (called
// from AeronauticsClient's VeilRenderLevelStageEvent listener at AFTER_SKY) — when restoring
// this hook for real chunk layers, drop that per-frame feed or keep exactly one of the two.
//
// Original (1.21 / NeoForge):
// @Mixin(value = LevelRenderer.class, priority = 990)
// public class LevelRendererMixin {
//     @Shadow @Nullable private ClientLevel level;
//     @Inject(method = "renderSectionLayer", at = @At(value = "INVOKE",
//             target = "Lnet/minecraft/client/renderer/ShaderInstance;apply()V", shift = At.Shift.AFTER))
//     public void aeronautics$setupLevititeShaders(RenderType renderType, double x, double y, double z,
//             Matrix4f frustrumMatrix, Matrix4f projectionMatrix, CallbackInfo ci,
//             @Local ShaderInstance shaderinstance, @Local LocalBooleanRef flag1) {
//         if (renderType == AeroRenderTypes.levititeGhosts()) {
//             flag1.set(false); // skip rendering
//         } else if (renderType == AeroRenderTypes.levitite()) {
//             Uniform time = shaderinstance.getUniform("time");
//             if (time != null) {
//                 long ticks = this.level.getGameTime() % 100000;
//                 time.set(ticks + Minecraft.getInstance().getFrameTime());
//             }
//             LevititeShaderManager.prepareShaderForWorld(shaderinstance, x, y, z);
//         }
//     }
//     @Inject(method = "renderSectionLayer", at = @At("TAIL"))
//     public void aeronautics$cleanupLevititeShaders(...) { /* reset shader for world */ }
// }
public class LevelRendererMixin {

}

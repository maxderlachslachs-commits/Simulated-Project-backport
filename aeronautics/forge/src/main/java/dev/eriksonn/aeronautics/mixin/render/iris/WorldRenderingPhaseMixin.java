package dev.eriksonn.aeronautics.mixin.render.iris;

// TODO 1.20.1 Veil-render deferred: this mixin targeted Iris 1.21 (net.irisshaders.iris) to map the
// custom levitite chunk render layers to WorldRenderingPhase.NONE. On Forge 1.20.1 Iris does not
// exist (Oculus has a different package layout) and the custom levitite block layers are not
// registered (onVeilRegisterBlockLayers is deferred), so the class is neutralized. UNREGISTERED
// from aeronautics.mixins.json ("render.iris.WorldRenderingPhaseMixin"); restore alongside the Veil
// render backend + an Oculus port of the hook.
//
// Original (1.21 / NeoForge):
// @Mixin(WorldRenderingPhase.class)
// public class WorldRenderingPhaseMixin {
//     @Inject(method = "fromTerrainRenderType", at = @At(value = "INVOKE",
//             target = "Lnet/minecraft/client/renderer/RenderType;tripwire()Lnet/minecraft/client/renderer/RenderType;"), cancellable = true)
//     private static void aeronautics$injectMaterialMapping(RenderType layer, CallbackInfoReturnable<WorldRenderingPhase> cir) {
//         if (layer == AeroRenderTypes.levitite() || layer == AeroRenderTypes.levititeGhosts())
//             cir.setReturnValue(WorldRenderingPhase.NONE);
//     }
// }
public class WorldRenderingPhaseMixin {
}

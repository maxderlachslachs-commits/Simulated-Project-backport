package dev.eriksonn.aeronautics.mixin.render.sodium;

// TODO 1.20.1 Veil-render deferred: this mixin targeted Sodium 0.6 (net.caffeinemc.mods.sodium,
// the 1.21 NeoForge package layout) to map the custom levitite chunk render layers onto Sodium's
// SOLID terrain material. On Forge 1.20.1 those Sodium classes are absent and the custom levitite
// block layers are not registered (onVeilRegisterBlockLayers is deferred), so the class is
// neutralized. UNREGISTERED from aeronautics.mixins.json ("render.sodium.DefaultMaterialsMixin");
// restore alongside the Veil render backend + an Embeddium/Rubidium port of the hook.
//
// Original (1.21 / NeoForge):
// @Mixin(DefaultMaterials.class)
// public class DefaultMaterialsMixin {
//     @Shadow @Final public static Material SOLID;
//     @Inject(method = "forRenderLayer", at = @At(value = "INVOKE",
//             target = "Lnet/minecraft/client/renderer/RenderType;translucent()Lnet/minecraft/client/renderer/RenderType;"), cancellable = true)
//     private static void aeronautics$injectMaterialMapping(RenderType layer, CallbackInfoReturnable<Material> cir) {
//         if (layer == AeroRenderTypes.levitite() || layer == AeroRenderTypes.levititeGhosts())
//             cir.setReturnValue(SOLID);
//     }
// }
public class DefaultMaterialsMixin {
}

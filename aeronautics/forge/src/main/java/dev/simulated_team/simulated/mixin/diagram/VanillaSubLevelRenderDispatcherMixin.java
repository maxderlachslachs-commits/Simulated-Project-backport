package dev.simulated_team.simulated.mixin.diagram;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.sublevel.render.dispatcher.VanillaSubLevelRenderDispatcher;
import dev.simulated_team.simulated.util.SimpleSubLevelGroupRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// TODO 1.20.1: UNREGISTERED from simulated.mixins.json. Targets upstream sable's
// VanillaSubLevelRenderDispatcher#setupDynamicEffects(ShaderInstance,ZZ) which does not exist in the
// Forge 1.20.1 backport's rewritten dispatcher (shading uniforms flow through applyShadingUniforms
// there, and the dynamic-shading/EndSea shader pipeline is deferred anyway). Restore by adding an
// equivalent hook point to the backport dispatcher when the deferred visuals land.
@Mixin(VanillaSubLevelRenderDispatcher.class)
public class VanillaSubLevelRenderDispatcherMixin {

    // 1.20.1: mod-class mixin target - remap=false (mod names identical in dev/prod)
    @WrapOperation(method = "renderSectionLayer", at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/sublevel/render/dispatcher/VanillaSubLevelRenderDispatcher;setupDynamicEffects(Lnet/minecraft/client/renderer/ShaderInstance;ZZ)V", ordinal = 0), remap = false)
    private void simulated$overrideNormalLighting(final ShaderInstance shader, final boolean onSubLevel, final boolean upload, final Operation<Void> original) {
        if (SimpleSubLevelGroupRenderer.RENDERING_SIMPLE) {
            original.call(shader, false, upload);
            return;
        }
        original.call(shader, onSubLevel, upload);
    }

}

package dev.ryanhcode.sable.mixin.water_occlusion;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.mixinterface.water_occlusion.CameraWaterOcclusionExtension;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * For now, we're okay with water fog in the camera.
 *
 * <p>1.20.1 backport: verbatim from upstream. javap-verified: {@code FogRenderer} on 1.20.1 invokes
 * {@code Camera#getFluidInCamera()} in exactly two (static) methods — {@code setupColor} and
 * {@code setupFog} — so the wildcard wrap applies twice, satisfying {@code require = 1}. All
 * {@code FogRenderer} methods (including lambdas) are static, matching the static handler.</p>
 */
@Mixin(FogRenderer.class)
public class FogRendererMixin {

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getFluidInCamera()Lnet/minecraft/world/level/material/FogType;"), require = 1)
    private static FogType sable$getFluidinCamera(final Camera instance, final Operation<FogType> original) {
        final CameraWaterOcclusionExtension camera = (CameraWaterOcclusionExtension) Minecraft.getInstance().gameRenderer.getMainCamera();
        camera.sable$setIgnoreOcclusion(true);
        final FogType type = original.call(instance);
        camera.sable$setIgnoreOcclusion(false);
        return type;
    }

}

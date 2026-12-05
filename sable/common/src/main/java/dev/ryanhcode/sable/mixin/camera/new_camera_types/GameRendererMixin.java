package dev.ryanhcode.sable.mixin.camera.new_camera_types;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinhelpers.camera.new_camera_types.SableCameraTypes;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Falls back to first-person right before camera setup if a SUB_LEVEL_VIEW camera type is active
 * but the camera entity is no longer riding something inside a sub-level.
 *
 * <p>1.20.1 ADAPTATION: {@code renderLevel} is {@code (FJLcom/mojang/blaze3d/vertex/PoseStack;)V}
 * on 1.20.1 (no {@code DeltaTracker}), so the handler captures no target parameters. The
 * {@code Camera.setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V}
 * invocation inside it is byte-identical to 1.21 (javap-verified).</p>
 */
@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Shadow @Final private Minecraft minecraft;

    @Inject(
            method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V", shift = At.Shift.BEFORE),
            require = 1
    )
    public void sable$setupCamera(final CallbackInfo ci) {
        final CameraType cameraType = this.minecraft.options.getCameraType();

        if (cameraType == SableCameraTypes.SUB_LEVEL_VIEW || cameraType == SableCameraTypes.SUB_LEVEL_VIEW_UNLOCKED) {
            final Entity vehicle = this.minecraft.cameraEntity.getVehicle();

            if (vehicle != null) {
                final SubLevel subLevel = Sable.HELPER.getContaining(this.minecraft.level, vehicle.position());

                if (subLevel != null) {
                    return;
                }
            }

            this.minecraft.options.setCameraType(CameraType.FIRST_PERSON);
        }
    }
}

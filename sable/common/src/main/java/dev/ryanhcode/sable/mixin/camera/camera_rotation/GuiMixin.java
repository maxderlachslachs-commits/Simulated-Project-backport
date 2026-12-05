package dev.ryanhcode.sable.mixin.camera.camera_rotation;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation.EntitySubLevelRotationHelper;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.entity.Entity;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fix f3 crosshair when riding entity in a sub-level: the debug crosshair is drawn from the
 * camera's yaw/pitch, which include the inherited sub-level orientation, so the sub-level part is
 * factored out (raw entity view rot + conjugate of the mounted orientation).
 *
 * <p>1.20.1 ADAPTATION: the 1.21 original redirects {@code Matrix4fStack.rotateX/rotateY} on the
 * model-view stack. On 1.20.1 {@code RenderSystem.getModelViewStack()} returns a
 * {@link PoseStack} and the debug crosshair applies
 * {@code mulPose(Axis.XN.rotationDegrees(camera.getXRot()))} then
 * {@code mulPose(Axis.YP.rotationDegrees(camera.getYRot()))} (javap-verified; the only two
 * {@code mulPose(Quaternionf)} calls in {@code renderCrosshair}, so ordinals 0/1). Note
 * {@code XN.rotationDegrees(v)} == {@code rotateX(-v)} and {@code YP.rotationDegrees(v)} ==
 * {@code rotateY(v)}, matching the 1.21 signs exactly. {@code Minecraft.getTimer()} does not exist
 * on 1.20.1; partial ticks come from {@code Minecraft.getFrameTime()} (established backport
 * pattern).</p>
 */
@Mixin(Gui.class)
public class GuiMixin {

    @Shadow @Final private Minecraft minecraft;

    @Inject(
            method = "renderCrosshair",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getModelViewStack()Lcom/mojang/blaze3d/vertex/PoseStack;"),
            require = 1
    )
    private void sable$onRenderCrosshair(final CallbackInfo ci, @Share("mountedOrientation") final LocalRef<Quaterniond> mountedOrientation) {
        final Camera camera = this.minecraft.gameRenderer.getMainCamera();
        final Entity entity = camera.getEntity();

        final float pt = this.minecraft.getFrameTime();
        final Quaterniond ridingOrientation = EntitySubLevelRotationHelper.getEntityOrientation(entity, (x) -> ((ClientSubLevel) x).renderPose(), pt, EntitySubLevelRotationHelper.Type.CAMERA);
        mountedOrientation.set(ridingOrientation);
    }

    @Redirect(
            method = "renderCrosshair",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V", ordinal = 0),
            require = 1
    )
    private void sable$redirectRotateX(final PoseStack stack, final Quaternionf quaternion, @Share("mountedOrientation") final LocalRef<Quaterniond> mountedOrientation) {
        if (mountedOrientation.get() != null) {
            final float pt = this.minecraft.getFrameTime();
            final Camera camera = this.minecraft.gameRenderer.getMainCamera();
            final Entity entity = camera.getEntity();

            // rotateX(-entity pitch), as the 1.21 original does via Matrix4fStack.rotateX.
            stack.mulPose(Axis.XN.rotationDegrees(entity.getViewXRot(pt)));
            return;
        }

        stack.mulPose(quaternion);
    }

    @Redirect(
            method = "renderCrosshair",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V", ordinal = 1),
            require = 1
    )
    private void sable$redirectRotateY(final PoseStack stack, final Quaternionf quaternion, @Share("mountedOrientation") final LocalRef<Quaterniond> mountedOrientation) {
        if (mountedOrientation.get() != null) {
            final float pt = this.minecraft.getFrameTime();
            final Camera camera = this.minecraft.gameRenderer.getMainCamera();
            final Entity entity = camera.getEntity();

            // rotateY(entity yaw), then remove the sub-level orientation from the crosshair ray.
            stack.mulPose(Axis.YP.rotationDegrees(entity.getViewYRot(pt)));
            stack.mulPose(new Quaternionf(mountedOrientation.get()).conjugate());
            return;
        }

        stack.mulPose(quaternion);
    }

}

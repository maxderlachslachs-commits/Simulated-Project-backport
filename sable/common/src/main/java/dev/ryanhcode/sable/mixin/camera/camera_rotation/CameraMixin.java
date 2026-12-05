package dev.ryanhcode.sable.mixin.camera.camera_rotation;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation.EntitySubLevelRotationHelper;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Rotates the camera by the inherited sub-level orientation while the camera entity rides (or has)
 * a sub-level, premultiplying it onto the camera quaternion inside {@code setRotation}.
 *
 * <p>Ported from the upstream <b>fabric</b> platform mixin ({@code fabric/.../camera_rotation/
 * CameraMixin}), which targets only the vanilla {@link Camera}, into the backport common module
 * (the neoforge variant of the same mixin relies on NeoForge's {@code ViewportEvent} patches).</p>
 *
 * <p>1.20.1 ADAPTATIONS (all javap-verified against the 1.20.1 jar):</p>
 * <ul>
 *   <li>No static {@code FORWARDS/UP/LEFT} constants exist on 1.20.1, and none are needed: 1.20.1's
 *       {@code setRotation(FF)} recomputes {@code forwards/up/left} from {@code this.rotation}
 *       <i>after</i> the {@code rotationYXZ} call this mixin injects behind, so the premultiplied
 *       quaternion flows into those vectors through the vanilla code itself.</li>
 *   <li>Euler write-back signs: 1.20.1 builds {@code rotation = rotationYXZ(-yRot*rad, xRot*rad, 0)}
 *       (the 1.21 quaternion convention differs), so the YXZ decomposition maps back as
 *       {@code yRot = -deg(euler.y)}, {@code xRot = deg(euler.x)} — identity when no sub-level
 *       orientation applies.</li>
 *   <li>The third-person redirect uses the real {@code setup} partial tick (captured with
 *       {@code @Local}) as the {@code getViewYRot/getViewXRot} argument. The upstream fabric code
 *       passed the redirected call's first argument ({@code this.yRot + 180}) as the partial tick —
 *       an angle, far outside [0,1] — which wildly extrapolates the lerp whenever
 *       {@code yRotO != yRot}; the intent is plainly the interpolated raw entity view rotation.</li>
 *   <li>Roll cannot reach the level view matrix from here on Forge 1.20.1 (vanilla/Forge rebuild it
 *       from Euler yaw/pitch plus the {@code ComputeCameraAngles} roll, not from the camera
 *       quaternion like 1.21). The forge module's {@code SableForgeClientEvents} supplies the roll
 *       through that event; consumers of {@code Camera.rotation()} (billboards, nametags, etc.) get
 *       the full premultiplied quaternion from this mixin directly.</li>
 * </ul>
 */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    @Final
    private Quaternionf rotation;

    @Shadow
    private float yRot;

    @Shadow
    private float xRot;

    @Shadow
    private Entity entity;

    @Shadow
    protected abstract void setRotation(float f, float g);

    @Redirect(
            method = "setup",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 1),
            require = 1
    )
    private void sable$redirectSetRotation(final Camera camera, final float f, final float g, @Local(argsOnly = true) final float partialTick) {
        // Detached (third-person) branch: this.yRot/xRot already contain the sub-level orientation
        // from the ordinal-0 setRotation call, so re-deriving from them would double-apply it. Use
        // the raw interpolated entity view rotation instead.
        this.setRotation(this.entity.getViewYRot(partialTick) + 180.0f, -this.entity.getViewXRot(partialTick));
    }

    @Inject(
            method = "setRotation",
            at = @At(value = "INVOKE", target = "Lorg/joml/Quaternionf;rotationYXZ(FFF)Lorg/joml/Quaternionf;", shift = At.Shift.AFTER, remap = false),
            require = 1
    )
    public void sable$rotateView(final float f, final float g, final CallbackInfo ci) {
        final float pt = Minecraft.getInstance().getFrameTime();
        final Quaterniond ridingOrientation = EntitySubLevelRotationHelper.getEntityOrientation(this.entity, (x) -> ((ClientSubLevel) x).renderPose(), pt, EntitySubLevelRotationHelper.Type.CAMERA);

        if (ridingOrientation != null) {
            this.rotation.premul(new Quaternionf(ridingOrientation));

            // Vanilla recomputes forwards/up/left from this.rotation right after this injection
            // point, so only the Euler yaw/pitch fields need the write-back here.
            final Vector3f euler = this.rotation.getEulerAnglesYXZ(new Vector3f());
            this.yRot = (float) -Math.toDegrees(euler.y);
            this.xRot = (float) Math.toDegrees(euler.x);
        }
    }
}

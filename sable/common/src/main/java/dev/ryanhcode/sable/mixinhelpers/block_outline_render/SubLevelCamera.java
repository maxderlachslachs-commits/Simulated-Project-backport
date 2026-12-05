package dev.ryanhcode.sable.mixinhelpers.block_outline_render;

import dev.ryanhcode.sable.companion.math.Pose3dc;
import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A {@link Camera} facade that reports the real render camera as seen from INSIDE a sub-level.
 *
 * <p>1.20.1 port of upstream {@code mixinhelpers/block_outline_render/SubLevelCamera} (the whole
 * {@code block_outline_render} package was missing from the backport, which is why block selection
 * outlines on a contraption stayed axis-aligned instead of following the ship's rotation).</p>
 *
 * <p>Vanilla's {@code renderHitOutline} draws the box camera-relative in world axes. Rather than trying
 * to rotate an AABB — which is impossible, an AABB has no orientation — the outline is drawn in the
 * sub-level's own frame: the caller pushes the plot-to-world pose onto the PoseStack and hands vanilla
 * this camera, whose position/rotation are expressed in sub-level space. The result is a genuine
 * oriented box for free.</p>
 */
@ApiStatus.Internal
public class SubLevelCamera extends Camera {

    private final Quaterniond inverseOrientation = new Quaterniond();
    private final Quaternionf inverseOrientationf = new Quaternionf();
    private final Vector3f rotationYXZ = new Vector3f();
    private final BlockPos.MutableBlockPos blockPosition = new BlockPos.MutableBlockPos();

    private Camera renderCamera;
    private Vec3 pos = Vec3.ZERO;

    public void setCamera(final Camera renderCamera) {
        this.renderCamera = renderCamera;
    }

    public void setPose(@Nullable final Pose3dc pose) {
        final Quaternionf rotation = this.rotation();

        if (pose != null) {
            final Vec3 localPos = pose.transformPositionInverse(this.renderCamera.getPosition());

            this.renderCamera.rotation().mul(this.inverseOrientationf.set(pose.orientation().invert(this.inverseOrientation)), rotation);

            this.blockPosition.set(localPos.x, localPos.y, localPos.z);
            this.pos = localPos;

            rotation.getEulerAnglesYXZ(this.rotationYXZ);
        } else {
            this.pos = this.renderCamera.getPosition();
            this.blockPosition.set(this.pos.x, this.pos.y, this.pos.z);
            this.rotationYXZ.set(this.renderCamera.getXRot(), this.renderCamera.getYRot(), 0);

            rotation.set(this.renderCamera.rotation());
        }

        this.getLookVector().set(0.0F, 0.0F, -1.0F).rotate(rotation);
        this.getUpVector().set(0.0F, 1.0F, 0.0F).rotate(rotation);
        this.getLeftVector().set(-1.0F, 0.0F, 0.0F).rotate(rotation);
    }

    public void clear() {
        this.renderCamera = null;
        this.pos = Vec3.ZERO;
    }

    public Camera getRenderCamera() {
        return this.renderCamera;
    }

    @Override
    public @NotNull Vec3 getPosition() {
        return this.pos;
    }

    @Override
    public @NotNull BlockPos getBlockPosition() {
        return this.blockPosition;
    }

    @Override
    public float getXRot() {
        return (float) (180.0 / Math.PI * -this.rotationYXZ.x);
    }

    @Override
    public float getYRot() {
        return (float) (180.0 / Math.PI * -this.rotationYXZ.y + 180.0);
    }

    @Override
    public @NotNull Entity getEntity() {
        return this.renderCamera.getEntity();
    }

    @Override
    public boolean isInitialized() {
        return this.renderCamera.isInitialized();
    }

    @Override
    public boolean isDetached() {
        return this.renderCamera.isDetached();
    }

    @Override
    public @NotNull NearPlane getNearPlane() {
        return this.renderCamera.getNearPlane();
    }

    @Override
    public @NotNull FogType getFluidInCamera() {
        return this.renderCamera.getFluidInCamera();
    }
}

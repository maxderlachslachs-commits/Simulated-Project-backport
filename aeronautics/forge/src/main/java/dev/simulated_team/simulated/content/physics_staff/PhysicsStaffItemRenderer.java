package dev.simulated_team.simulated.content.physics_staff;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModelRenderer;
import com.simibubi.create.foundation.item.render.PartialItemModelRenderer;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.simulated_team.simulated.SimulatedClient;
import dev.simulated_team.simulated.index.SimPartialModels;
import dev.simulated_team.simulated.index.SimRenderTypes;
import dev.simulated_team.simulated.util.SimDistUtil;
import dev.simulated_team.simulated.util.SimMathUtils;
import foundry.veil.Veil;
import foundry.veil.api.compat.IrisCompat;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.*;
import java.lang.Math;
import java.util.UUID;

public class PhysicsStaffItemRenderer extends CustomRenderedItemModelRenderer {
    /**
     * 1.20.1: hard ceiling on how far the staff may lean toward the drag anchor, in radians.
     * Upstream applies {@code quat.slerp(identity, 0.6f)}, which scales the aim rotation but leaves it
     * unbounded, so a degenerate aim quaternion (anchor almost directly behind the view) throws the model
     * around and occasionally flips it. 15 degrees is the requested "slight lean".
     */
    private static final float MAX_AIM_TILT = (float) Math.toRadians(15.0);

    private static final Vector3d focusPos = new Vector3d();
    private static final Matrix4f itemProjMat = new Matrix4f();

    /**
     * 1.20.1: where the beam leaves the staff, as a camera-relative world offset.
     *
     * <p>{@link #focusPos} is the cube centre in first-person item view space, drawn with
     * {@link #itemProjMat}. Project it to the screen with that matrix, cast the screen point back through
     * the world projection to get the matching view ray, then put the point back at its original
     * distance along that ray and rotate view space into world space. Upstream's inverse-projection
     * chain plus the {@code 100 / fov} rescale does not survive the 1.20.1 item/world projection split
     * and puts the beam origin somewhere off to the side of the staff.</p>
     */
    public static Vec3 getFirstPersonFocusPos(final float pt) {
        final GameRenderer gameRenderer = Minecraft.getInstance().gameRenderer;
        final Camera camera = gameRenderer.getMainCamera();

        final Vector3d captured = new Vector3d(PhysicsStaffItemRenderer.focusPos);
        final double distance = captured.length();
        if (distance < 1.0E-6) {
            return Vec3.ZERO;
        }

        final Vector4f clip = new Vector4f((float) captured.x, (float) captured.y, (float) captured.z, 1.0f);
        itemProjMat.transform(clip);
        if (Math.abs(clip.w) < 1.0E-6f) {
            return Vec3.ZERO;
        }
        final float ndcX = clip.x / clip.w;
        final float ndcY = clip.y / clip.w;

        final Matrix4f worldProj = gameRenderer.getProjectionMatrix(gameRenderer.getFov(camera, pt, true));
        final Vector4f onNearPlane = new Vector4f(ndcX, ndcY, -1.0f, 1.0f);
        worldProj.invert(new Matrix4f()).transform(onNearPlane);
        if (Math.abs(onNearPlane.w) < 1.0E-6f) {
            return Vec3.ZERO;
        }

        final Vector3f direction = new Vector3f(onNearPlane.x / onNearPlane.w, onNearPlane.y / onNearPlane.w, onNearPlane.z / onNearPlane.w);
        if (direction.lengthSquared() < 1.0E-12f) {
            return Vec3.ZERO;
        }
        direction.normalize().mul((float) distance);

        final Matrix4f viewRotation = new Matrix4f()
                .rotate(Axis.XP.rotationDegrees(camera.getXRot()))
                .rotate(Axis.YP.rotationDegrees(camera.getYRot() + 180.0f));
        viewRotation.invert().transformPosition(direction);
        return new Vec3(direction.x, direction.y, direction.z);
    }

    @Override
    protected void render(final ItemStack stack, final CustomRenderedItemModel model, final PartialItemModelRenderer renderer, final ItemDisplayContext context, final PoseStack ms,
                          final MultiBufferSource buffer, final int light, final int overlay) {
        float openAmount = 0;
        float cubeScale = 0;
        final PhysicsStaffClientHandler clientHandler = SimulatedClient.PHYSICS_STAFF_CLIENT_HANDLER;
        final Minecraft minecraft = Minecraft.getInstance();

        final float partialTicks = AnimationTickHolder.getPartialTicks();

        // only staffs held in a players hand should attempt to render opened
        final Player player = SimDistUtil.getClientPlayer();

        if (player != null && (context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)) {
            if (player.getMainHandItem() == stack || player.getOffhandItem() == stack) {
                // smooth lerping for your own staff you're holding
                openAmount = Mth.lerp(partialTicks, clientHandler.previousExtension, clientHandler.extension);
                cubeScale = Mth.lerp(partialTicks, clientHandler.previousCubeScale, clientHandler.cubeScale);
            } else {
                // look up existing beams for their associated player
                for (final UUID playerUUID : clientHandler.beams.keySet()) {
                    final Player otherPlayer = minecraft.level.getPlayerByUUID(playerUUID);
                    if (otherPlayer != null && (otherPlayer.getMainHandItem() == stack || otherPlayer.getOffhandItem() == stack)) {
                        openAmount = Mth.lerp(partialTicks, clientHandler.beams.get(playerUUID).previousExtension, clientHandler.beams.get(playerUUID).extension);
                        cubeScale = Mth.lerp(partialTicks, clientHandler.beams.get(playerUUID).previousCubeScale, clientHandler.beams.get(playerUUID).cubeScale);
                        break;
                    }
                }
            }
        }

        final float tiltAmount = Mth.lerp(partialTicks, clientHandler.previousTilt, clientHandler.tilt);
        final Quaternionf utilQuat = new Quaternionf();

        // 1.20.1: Veil's Iris check maps onto Oculus through Sable's shim (Veil.iris() = Oculus loaded,
        // IrisCompat.isPackInUse() = a shader pack is active), as upstream does with real Iris.
        boolean shadersActive = Veil.iris() && IrisCompat.isPackInUse();

        if (context.firstPerson()) {
            if (clientHandler.getDragSession() != null) {
                final PhysicsStaffClientHandler.ClientDragSession dragSession = clientHandler.getDragSession();

                final Quaternionf rotation = minecraft.gameRenderer.getMainCamera().rotation();
                final Vector3d globalAnchor = ((ClientSubLevel) dragSession.dragSubLevel()).renderPose().transformPosition(new Vector3d(dragSession.dragLocalAnchor()));
                final Vector3d dirToAnchor = globalAnchor.sub(JOMLConversion.toJOML(player.getEyePosition(partialTicks))).normalize();
                rotation.transformInverse(dirToAnchor);

                final Quaternionf quat = SimMathUtils.getQuaternionfFromVectorRotation(new Vector3d(0.0, 0.0, -1.0), dirToAnchor);

                // 1.20.1: CLAMP the aim rotation to MAX_AIM_TILT.
                //
                // getQuaternionfFromVectorRotation builds the "half-way" quaternion
                // (cross, 1 + dot) and normalises it. As dirToAnchor approaches the OPPOSITE of the
                // reference axis, dot -> -1, so w -> 0 and the quaternion degenerates: normalising then
                // amplifies whatever tiny numerical noise is in the cross product, and the staff snaps
                // through arbitrary orientations frame to frame. That is the "it gets thrown around and
                // sometimes flips right over" the user reports; the slerp toward identity only scales the
                // rotation by 0.6, it does not bound it, so a degenerate quat still yields a huge angle.
                // Clamping the ANGLE (axis untouched) keeps the staff pointing the right way while making
                // the flip mathematically impossible. Requested behaviour: a slight lean, not a swing.
                sable$clampRotation(quat, MAX_AIM_TILT);

                ms.mulPose(utilQuat.identity().rotateY(-Mth.HALF_PI));
                ms.mulPose(quat);
                ms.mulPose(utilQuat.identity().rotateY(Mth.HALF_PI));
            }
            final float tiltMultiplier = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND ? -1.0f : 1.0f;

            ms.mulPose(utilQuat.identity().rotateZ((float) Math.toRadians((tiltAmount * 0.5 + 0.5) * -61.0f) * tiltMultiplier));
        }


        renderer.render(model.getOriginalModel(), Sheets.cutoutBlockSheet(), light);

        renderer.render(SimPartialModels.PHYSICS_STAFF_CORE.get(), SimRenderTypes.itemGlowingSolid(shadersActive), LightTexture.FULL_BRIGHT);
        renderer.render(SimPartialModels.PHYSICS_STAFF_CORE_GLOW.get(), SimRenderTypes.itemGlowingTranslucent(shadersActive), LightTexture.FULL_BRIGHT);
        final float worldTime = AnimationTickHolder.getRenderTime() / 20;

        ms.pushPose();
        ms.translate(0, 6.5 / 16.0, 0);
        renderer.render(SimPartialModels.PHYSICS_STAFF_RING.get(), Sheets.cutoutBlockSheet(), light);
        ms.popPose();

        ms.translate(0, 9 / 16.0, 0);
        for (int i = 0; i < 2; i++) {
            ms.pushPose();
            ms.mulPose(Axis.YP.rotationDegrees(i * 180));
            ms.translate(-3 / 16.0, 0, 0);
            ms.mulPose(Axis.ZP.rotationDegrees(openAmount * 20));
            renderer.render(SimPartialModels.PHYSICS_STAFF_SIGMA.get(), Sheets.cutoutBlockSheet(), light);
            ms.popPose();
        }
        ms.translate(0, 6 / 16.0, 0);

        if (context.firstPerson()) {
            if (clientHandler.getDragSession() != null) {
                clientHandler.lastCubeOrientation.set(clientHandler.getDragSession().dragOrientation());
            }

            final Matrix4f m = new Matrix4f(ms.last().pose());
            m.m30(0).m31(0).m32(0);
            m.invert();
            m.rotate(clientHandler.lastCubeOrientation);
            ms.mulPoseMatrix(m); // 1.20.1: PoseStack has no mulPose(Matrix4f)
        }

        cubeScale = Mth.lerp(cubeScale, -0.05f, 1f);
        cubeScale = Mth.clamp(cubeScale, 0, 1);
        cubeScale *= 0.8f;
        ms.scale(cubeScale, cubeScale, cubeScale);
        renderer.render(SimPartialModels.PHYSICS_STAFF_INNER_CUBE.get(), SimRenderTypes.itemGlowingSolid(shadersActive), LightTexture.FULL_BRIGHT);

        if (context.firstPerson()) {
            final Vector3f focusPoint = new Vector3f();
            ms.last().pose().transformPosition(focusPoint);

            itemProjMat.set(RenderSystem.getProjectionMatrix());
            focusPos.set(focusPoint.x, focusPoint.y, focusPoint.z);
        }

        ms.scale(1.2f, 1.2f, 1.2f);
        renderer.render(SimPartialModels.PHYSICS_STAFF_OUTER_CUBE.get(), SimRenderTypes.itemGlowingTranslucent(shadersActive), LightTexture.FULL_BRIGHT);

        // Iris doesn't allow individual render types to be ended, so all batches must be ended for the translucent parts to draw correctly
        if (Veil.iris() && !shadersActive) {
            Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
        }
    }

    /**
     * Clamps {@code quat}'s rotation angle to {@code maxAngle} in place, keeping its axis. A unit
     * quaternion encodes the angle as {@code 2*acos(w)}; rebuilding it from the same axis with a smaller
     * angle keeps the direction of the lean and only limits its magnitude. Degenerate quaternions (axis
     * length ~0, i.e. the anchor exactly in front of or behind the view) collapse to identity instead of
     * being normalised into noise.
     */
    private static void sable$clampRotation(final Quaternionf quat, final float maxAngle) {
        quat.normalize();

        // acos is only defined on [-1, 1]; w can land marginally outside it after normalisation.
        final float w = Mth.clamp(quat.w(), -1.0f, 1.0f);
        final float angle = 2.0f * (float) Math.acos(w);
        if (angle <= maxAngle) {
            return;
        }

        final float axisLength = (float) Math.sqrt(quat.x() * quat.x() + quat.y() * quat.y() + quat.z() * quat.z());
        if (axisLength < 1.0e-6f) {
            quat.identity();
            return;
        }

        final float half = maxAngle * 0.5f;
        final float scale = (float) Math.sin(half) / axisLength;
        quat.set(quat.x() * scale, quat.y() * scale, quat.z() * scale, (float) Math.cos(half));
    }
}
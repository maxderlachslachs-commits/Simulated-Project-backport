package dev.simulated_team.simulated.content.physics_staff;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.AllSpecialTextures;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.LevelPoseProviderExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.SimulatedClient;
import dev.simulated_team.simulated.index.SimItems;
import dev.simulated_team.simulated.index.SimRenderTypes;
import dev.simulated_team.simulated.util.SimLevelUtil;
import foundry.veil.api.client.color.Color;
import foundry.veil.api.client.render.MatrixStack;
import foundry.veil.api.event.VeilRenderLevelStageEvent;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.jetbrains.annotations.Nullable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3dc;

import java.util.List;
import java.util.UUID;

public class PhysicsStaffRenderHandler {

    @Nullable
    private static BlockPos hoverBlockPos = null;

    /**
     * Renders the selection / hovering box for the staff
     */
    public static void renderSelectionBox(final VeilRenderLevelStageEvent.Stage stage, final LevelRenderer renderer, final MultiBufferSource.BufferSource bufferSource, final MatrixStack ps, final Matrix4fc frustrumMat, final Matrix4fc projectionMat, final int renderTick, final float partialTicks, final Camera camera, final Frustum frustrum) {
        if (stage != VeilRenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        if (Minecraft.getInstance().options.hideGui) {
            return;
        }

        ps.matrixPush();
        SimulatedClient.PHYSICS_STAFF_CLIENT_HANDLER.onRender(ps.toPoseStack());
        ps.matrixPop();

        final Minecraft minecraft = Minecraft.getInstance();
        final LocalPlayer player = minecraft.player;

        if (!player.getItemInHand(InteractionHand.MAIN_HAND).is(SimItems.PHYSICS_STAFF.get()) &&
                !player.getItemInHand(InteractionHand.OFF_HAND).is(SimItems.PHYSICS_STAFF.get())) {
            return;
        }

        final Vec3 cameraPos = camera.getPosition();

        final Level level = player.level();
        renderAllLocks(bufferSource, ps, level, cameraPos);

        updateHoverPos(minecraft, player);

        if (hoverBlockPos != null) {
            final Color color = new Color(191.0f / 255.0f, 191.0f / 255.0f, 191.0f / 255.0f, 1.0f);

            // 1.20.1: hoverBlockPos is a raw PLOT-space BlockPos - updateHoverPos only ever assigns it
            // from a hit/drag anchor that lives inside a sub-level (see the getContaining guard there),
            // i.e. ~2e7 blocks from the world origin. showCluster feeds those integer positions straight
            // into the Outliner, which renders in camera-relative WORLD space, so the highlight ended up
            // projected almost purely from camera rotation -> glued to the screen. Project the box out of
            // the sub-level first; because the projected centre is fractional (and rotated) it can no
            // longer be expressed as a BlockPos cluster, so this uses the AABB outline instead - for a
            // single block the cluster outline and the unit-box outline draw the same faces/edges.
            // hoverBlockPos itself stays UNPROJECTED: it is the sub-level-local anchor the staff logic
            // uses. See SimLevelUtil#projectOutlineOutOfSubLevel.
            // 2026-08-18: the projected-AABB approach (kept below as the non-sub-level fallback) hit the
            // documented catnip limitation - Outliner draws WORLD-axis-aligned boxes only, so on a rotated
            // ship the staff highlight sat axis-aligned with zero rotation next to the block. This stage
            // handler already runs with the render matrices in hand, so the sub-level box is now drawn
            // directly: the unit cell's edges are transformed by the sub-level's renderPose - the same pose
            // the ship geometry renders with - which makes the highlight hug the block at any orientation.
            final ClientSubLevel hoverSubLevel = (ClientSubLevel) Sable.HELPER.getContainingClient(hoverBlockPos);
            if (hoverSubLevel != null) {
                drawRotatedHoverBox(bufferSource, ps.toPoseStack(), hoverSubLevel, hoverBlockPos, cameraPos, partialTicks);
            } else {
                // Not inside a sub-level after all - a world-space AABB is correct as-is.
                Outliner.getInstance().showAABB("physicsStaffSelection", new AABB(hoverBlockPos))
                        .colored(color.rgb())
                        .disableLineNormals()
                        .lineWidth(1 / 32f)
                        .withFaceTexture(AllSpecialTextures.CHECKERED);
            }
        }
    }

    /**
     * Draws the staff hover highlight as a wireframe of the hovered block cell, every edge transformed by
     * the sub-level's render pose in double precision. Unlike a catnip Outliner AABB this follows the
     * ship's rotation exactly (the transform is the one the ship geometry itself renders with; see the
     * project note "sublevel-outline-transform-is-proven-correct"). Staff palette: light gray, opaque.
     */
    private static void drawRotatedHoverBox(final MultiBufferSource.BufferSource bufferSource,
                                            final PoseStack poseStack,
                                            final ClientSubLevel subLevel,
                                            final BlockPos pos,
                                            final Vec3 cameraPos,
                                            final float partialTicks) {
        final Pose3dc pose = subLevel.renderPose(partialTicks);
        final VertexConsumer consumer = bufferSource.getBuffer(RenderType.lines());
        final Matrix4f matrix = poseStack.last().pose();
        final Matrix3f normalMatrix = poseStack.last().normal();

        Shapes.block().forAllEdges((x1, y1, z1, x2, y2, z2) -> {
            final Vec3 a = pose.transformPosition(new Vec3(pos.getX() + x1, pos.getY() + y1, pos.getZ() + z1));
            final Vec3 b = pose.transformPosition(new Vec3(pos.getX() + x2, pos.getY() + y2, pos.getZ() + z2));

            final float ax = (float) (a.x - cameraPos.x);
            final float ay = (float) (a.y - cameraPos.y);
            final float az = (float) (a.z - cameraPos.z);
            final float bx = (float) (b.x - cameraPos.x);
            final float by = (float) (b.y - cameraPos.y);
            final float bz = (float) (b.z - cameraPos.z);

            float nx = bx - ax;
            float ny = by - ay;
            float nz = bz - az;
            final float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (length < 1.0E-6F) {
                return;
            }
            nx /= length;
            ny /= length;
            nz /= length;

            consumer.vertex(matrix, ax, ay, az).color(0.75F, 0.75F, 0.75F, 1.0F).normal(normalMatrix, nx, ny, nz).endVertex();
            consumer.vertex(matrix, bx, by, bz).color(0.75F, 0.75F, 0.75F, 1.0F).normal(normalMatrix, nx, ny, nz).endVertex();
        });

        bufferSource.endBatch(RenderType.lines());
    }

    /**
     * Updates the hovered block position
     */
    private static void updateHoverPos(final Minecraft minecraft, final LocalPlayer player) {
        final ClientLevel level = minecraft.level;
        final float partialTicks = minecraft.getFrameTime(); // 1.20.1: no DeltaTracker/getTimer

        hoverBlockPos = null;

        final PhysicsStaffClientHandler.ClientDragSession dragSession = SimulatedClient.PHYSICS_STAFF_CLIENT_HANDLER.getDragSession();

        if (dragSession != null) {
            final Vector3dc localAnchor = dragSession.dragLocalAnchor();
            hoverBlockPos = BlockPos.containing(localAnchor.x(), localAnchor.y(), localAnchor.z());
            return;
        }

        final LevelPoseProviderExtension extension = (LevelPoseProviderExtension) level;
        extension.sable$pushPoseSupplier(x -> ((ClientSubLevel) x).renderPose());
        final HitResult hit = player.pick(PhysicsStaffItem.RANGE, partialTicks, false);
        extension.sable$popPoseSupplier();

        if (!(hit instanceof final BlockHitResult blockHitResult) || blockHitResult.getType() == HitResult.Type.MISS) {
            return;
        }

        final Vec3 hitLocation = hit.getLocation();

        final SubLevel subLevel = Sable.HELPER.getContaining(level, hitLocation);
        if (subLevel == null) {
            return;
        }

        hoverBlockPos = blockHitResult.getBlockPos();
    }

    /**
     * Renders all the locks our client is aware about
     */
    private static void renderAllLocks(final MultiBufferSource.BufferSource bufferSource, final MatrixStack ps, final Level level, final Vec3 cameraPos) {
        final Minecraft client = Minecraft.getInstance();
        final List<UUID> locks = SimulatedClient.PHYSICS_STAFF_CLIENT_HANDLER.getLocks(level);
        final SubLevelContainer container = SubLevelContainer.getContainer(level);

        for (final UUID lock : locks) {
            final SubLevel subLevel = container.getSubLevel(lock);

            if (!(subLevel instanceof final ClientSubLevel clientSubLevel)) continue;

            ps.matrixPush();
            final Vector3dc renderPos = clientSubLevel.renderPose().position();
            ps.translate(renderPos.x() - cameraPos.x(), renderPos.y() - cameraPos.y(), renderPos.z() - cameraPos.z());
            ps.rotate(client.getEntityRenderDispatcher().cameraOrientation());

            final VertexConsumer buffer = bufferSource.getBuffer(SimRenderTypes.lock());

            final PoseStack.Pose pose = ps.pose();
            final int color = 0xffffffff;
            buffer.vertex(pose.pose(), 0.0f - 0.5f, 0.0f - 0.5f, 0.0f).color(color).uv(0.0f, 1.0f).uv2(LightTexture.FULL_BRIGHT).endVertex();
            buffer.vertex(pose.pose(), 0.0f - 0.5f, 1.0f - 0.5f, 0.0f).color(color).uv(0.0f, 0.0f).uv2(LightTexture.FULL_BRIGHT).endVertex();
            buffer.vertex(pose.pose(), 1.0f - 0.5f, 1.0f - 0.5f, 0.0f).color(color).uv(1.0f, 0.0f).uv2(LightTexture.FULL_BRIGHT).endVertex();
            buffer.vertex(pose.pose(), 1.0f - 0.5f, 0.0f - 0.5f, 0.0f).color(color).uv(1.0f, 1.0f).uv2(LightTexture.FULL_BRIGHT).endVertex();

            ps.matrixPop();
        }
    }

}

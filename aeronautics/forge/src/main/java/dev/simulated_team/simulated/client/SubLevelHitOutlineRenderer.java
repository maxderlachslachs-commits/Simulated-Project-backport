package dev.simulated_team.simulated.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.client.event.RenderHighlightEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Draws the block-selection outline for blocks on sub-levels. Restored 2026-08-18.
 *
 * <p>History, so this does not get "improved" away again: sable's clip writes PLOT-space coordinates
 * (~2.05e7) into {@code Minecraft#hitResult}, so the vanilla highlight draws the box millions of blocks
 * away — invisible. A July version of this class fixed that but re-drew an axis-aligned AABB, wrong on
 * ROTATED ships. It was then retired (2026-08-15) in favour of a sable-side
 * {@code block_outline_render.LevelRendererMixin} rewrite, which after eleven attempts was deleted
 * outright (2026-08-17) — leaving NO outline at all. This class is the single outline path now.</p>
 *
 * <p>The rotation problem the July version had is solved here without any mixin: instead of an AABB,
 * every edge of the block's actual {@link VoxelShape} is transformed by the sub-level's
 * {@code renderPose(partialTick)} in double precision — the same pose the ship's geometry renders
 * with, whose {@code transformPosition} was numerically verified exact (corners land to 4e-14, see
 * project memory "sublevel-outline-transform-is-proven-correct"). The outline therefore hugs blocks
 * on translated AND rotated ships, and moves with the ship every frame.</p>
 */
public final class SubLevelHitOutlineRenderer {

   private SubLevelHitOutlineRenderer() {
   }

   /**
    * @return true when the hit is a sub-level block and the outline was drawn here — the caller must
    * then cancel the vanilla highlight (which would draw at raw plot coordinates).
    */
   public static boolean render(final RenderHighlightEvent.Block event) {
      final Minecraft minecraft = Minecraft.getInstance();
      final ClientLevel level = minecraft.level;
      if (level == null || minecraft.player == null) {
         return false;
      }
      final BlockHitResult hit = event.getTarget();
      if (hit.getType() != HitResult.Type.BLOCK) {
         return false;
      }
      final BlockPos pos = hit.getBlockPos();
      final ClientSubLevel subLevel = Sable.HELPER.getContainingClient(pos);
      if (subLevel == null) {
         return false; // ordinary world block - vanilla handles it
      }
      final BlockState state = level.getBlockState(pos);
      if (state.isAir()) {
         return false;
      }
      final VoxelShape shape = state.getShape(level, pos, CollisionContext.of(minecraft.player));
      if (shape.isEmpty()) {
         return false;
      }

      final Pose3dc pose = subLevel.renderPose(event.getPartialTick());
      final Vec3 camera = event.getCamera().getPosition();
      final MultiBufferSource bufferSource = event.getMultiBufferSource();
      if (bufferSource == null) {
         return false;
      }
      final VertexConsumer consumer = bufferSource.getBuffer(RenderType.lines());
      final PoseStack poseStack = event.getPoseStack();
      final Matrix4f matrix = poseStack.last().pose();
      final Matrix3f normalMatrix = poseStack.last().normal();

      shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
         // Plot-space corner -> world space through the render pose, in doubles; only the small
         // camera-relative remainder is handed to float vertices.
         final Vec3 a = pose.transformPosition(new Vec3(pos.getX() + x1, pos.getY() + y1, pos.getZ() + z1));
         final Vec3 b = pose.transformPosition(new Vec3(pos.getX() + x2, pos.getY() + y2, pos.getZ() + z2));

         final float ax = (float) (a.x - camera.x);
         final float ay = (float) (a.y - camera.y);
         final float az = (float) (a.z - camera.z);
         final float bx = (float) (b.x - camera.x);
         final float by = (float) (b.y - camera.y);
         final float bz = (float) (b.z - camera.z);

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

         // Vanilla's highlight colour: black at 40% alpha.
         consumer.vertex(matrix, ax, ay, az).color(0.0F, 0.0F, 0.0F, 0.4F).normal(normalMatrix, nx, ny, nz).endVertex();
         consumer.vertex(matrix, bx, by, bz).color(0.0F, 0.0F, 0.0F, 0.4F).normal(normalMatrix, nx, ny, nz).endVertex();
      });

      return true;
   }
}

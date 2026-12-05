package dev.simulated_team.simulated.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A rotation-aware replacement for catnip {@code Outliner} boxes that sit on sub-levels. Added
 * 2026-08-18 after the physics staff fix proved the pattern.
 *
 * <p>catnip's Outliner draws WORLD-axis-aligned boxes only, so every outline the July port projected
 * out of plot space (staff hover, honey glue, merging glue, spring anchors, typewriter binding) sat
 * axis-aligned next to the block on a tilted ship — the documented "world-axis-aligned box on a tilted
 * ship" limitation. This registry mirrors the Outliner submission model (string keys, re-submitted
 * every tick, entries expire when no longer refreshed) but draws each box itself: the 12 edges of the
 * PLOT-space AABB are transformed by the owning sub-level's {@code renderPose(partialTick)} in double
 * precision — the same pose the ship geometry renders with — so the box hugs the ship at any
 * orientation.</p>
 *
 * <p>Call sites branch: boxes on a sub-level come here, world-space boxes keep the original catnip
 * chain (which is correct as-is there, fat textured edges and all). Style trade-off, accepted when the
 * staff was fixed: thin colored lines instead of catnip's fat textured edges; face textures and
 * highlighted faces are not reproduced.</p>
 *
 * <p>Rendered from {@code SimulatedCommonClientEvents}' Veil stage bridge at AFTER_TRANSLUCENT_BLOCKS
 * — the stage the staff handler already draws lines in. Submissions come from client tick handlers;
 * both run on the render thread, the map is concurrent out of caution only.</p>
 */
public final class RotatedSubLevelOutliner {

    private record Entry(ClientSubLevel subLevel, AABB plotBox, int color, long expiresAtGameTime) {
    }

    private static final Map<String, Entry> ENTRIES = new ConcurrentHashMap<>();

    private RotatedSubLevelOutliner() {
    }

    /**
     * Shows (or refreshes) a box for one render tick. Mirrors {@code Outliner#showAABB} semantics:
     * submitters call this every client tick while the box should stay visible; an entry not refreshed
     * expires after its tick ends.
     *
     * @param plotBox the box in PLOT space (sub-level-local world coordinates, ~2.05e7)
     * @param color   RGB, same int constants the catnip chains used ({@code SimColors.*})
     */
    public static void show(final String key, final ClientSubLevel subLevel, final AABB plotBox, final int color) {
        final ClientLevel level = Minecraft.getInstance().level;
        final long now = level != null ? level.getGameTime() : 0L;
        ENTRIES.put(key, new Entry(subLevel, plotBox, color, now + 1));
    }

    /**
     * Draws all live boxes. Called once per frame from the AFTER_TRANSLUCENT_BLOCKS stage.
     */
    public static void render(final MultiBufferSource.BufferSource bufferSource, final PoseStack poseStack,
                              final Vec3 cameraPos, final float partialTicks) {
        if (ENTRIES.isEmpty()) {
            return;
        }
        final ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            ENTRIES.clear();
            return;
        }
        final long now = level.getGameTime();
        ENTRIES.values().removeIf(entry -> now > entry.expiresAtGameTime());
        if (ENTRIES.isEmpty()) {
            return;
        }

        final VertexConsumer consumer = bufferSource.getBuffer(RenderType.lines());
        final Matrix4f matrix = poseStack.last().pose();
        final Matrix3f normalMatrix = poseStack.last().normal();

        for (final Entry entry : ENTRIES.values()) {
            drawBox(consumer, matrix, normalMatrix, entry, cameraPos, partialTicks);
        }

        bufferSource.endBatch(RenderType.lines());
    }

    private static void drawBox(final VertexConsumer consumer, final Matrix4f matrix, final Matrix3f normalMatrix,
                                final Entry entry, final Vec3 cameraPos, final float partialTicks) {
        final Pose3dc pose = entry.subLevel().renderPose(partialTicks);
        final AABB box = entry.plotBox();
        final float red = (entry.color() >> 16 & 0xFF) / 255.0F;
        final float green = (entry.color() >> 8 & 0xFF) / 255.0F;
        final float blue = (entry.color() & 0xFF) / 255.0F;

        final double[] xs = {box.minX, box.maxX};
        final double[] ys = {box.minY, box.maxY};
        final double[] zs = {box.minZ, box.maxZ};

        // The 12 edges of the box: for each axis, the 4 edges that run along it.
        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                drawEdge(consumer, matrix, normalMatrix, pose, cameraPos, red, green, blue,
                        xs[0], ys[a], zs[b], xs[1], ys[a], zs[b]); // along X
                drawEdge(consumer, matrix, normalMatrix, pose, cameraPos, red, green, blue,
                        xs[a], ys[0], zs[b], xs[a], ys[1], zs[b]); // along Y
                drawEdge(consumer, matrix, normalMatrix, pose, cameraPos, red, green, blue,
                        xs[a], ys[b], zs[0], xs[a], ys[b], zs[1]); // along Z
            }
        }
    }

    private static void drawEdge(final VertexConsumer consumer, final Matrix4f matrix, final Matrix3f normalMatrix,
                                 final Pose3dc pose, final Vec3 cameraPos, final float red, final float green, final float blue,
                                 final double x1, final double y1, final double z1,
                                 final double x2, final double y2, final double z2) {
        final Vec3 a = pose.transformPosition(new Vec3(x1, y1, z1));
        final Vec3 b = pose.transformPosition(new Vec3(x2, y2, z2));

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

        consumer.vertex(matrix, ax, ay, az).color(red, green, blue, 1.0F).normal(normalMatrix, nx, ny, nz).endVertex();
        consumer.vertex(matrix, bx, by, bz).color(red, green, blue, 1.0F).normal(normalMatrix, nx, ny, nz).endVertex();
    }
}

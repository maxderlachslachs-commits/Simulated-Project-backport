package dev.simulated_team.simulated.util;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.LevelPoseProviderExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SimLevelUtil {

    /**
     * 1.20.1: shared "make this outline renderable" projection for catnip's {@code Outliner}.
     *
     * <p>The Outliner bakes camera-relative WORLD coordinates ({@code AABBOutline#render} moves the
     * box by {@code camera.scale(-1)} against the real render-level pose). Client interaction
     * handlers however build their preview boxes straight out of sub-level data -
     * {@code Minecraft#hitResult} / {@code Entity#getBoundingBox()} inside an assembled contraption
     * resolve to the sub-level's PLOT-space coordinates, which sit ~2e7 blocks from the world origin
     * (the plotyard origin is {@code SubLevelContainer.DEFAULT_ORIGIN} plots out). Handing that to the
     * Outliner drew the preview effectively at infinity, so its projected position depended only on
     * camera ROTATION - the highlight looked glued to the screen and its quads degenerated at float
     * precision. Same root cause and same fix as {@code ClientRopeItemHandler}.</p>
     *
     * <p>Only the RENDER copy may be projected; every sub-level-local decision (validity, range,
     * attachment, {@code getContaining} lookups, and the input to further {@code projectOutOfSubLevel}
     * calls) has to keep using the raw plot-space box.</p>
     *
     * <p>The box is translated by the projection of its centre rather than projected corner-by-corner:
     * the Outliner can only draw axis-aligned boxes, so re-deriving min/max from a rotated sub-level
     * pose would inflate the outline. Translating keeps the exact size and puts it in the right place;
     * on a rotated vehicle the outline is world-axis-aligned instead of block-aligned, which is the
     * closest the AABB-only Outliner API can get.</p>
     *
     * <p>When the position is not inside any sub-level {@code projectOutOfSubLevel} is the identity,
     * so this is safe to call unconditionally on world-space boxes.</p>
     */
    public static AABB projectOutlineOutOfSubLevel(final Level level, final AABB box) {
        // 1.20.1: projectOutOfSubLevel resolves the sub-level's pose through the level's pose-supplier
        // stack, whose DEFAULT entry is SubLevel::logicalPose (see clip_overwrite.ClientLevelMixin) - the
        // un-interpolated end-of-tick pose. Block geometry is drawn with renderPose(partialTick), so an
        // outline projected with the logical pose sits where the ship WILL be at the end of the tick and
        // visibly detaches from the block while the ship moves or rotates (it snaps once per tick rather
        // than drifting). Push the render pose for the duration of the projection so the outline is
        // resolved against the same pose the model was drawn with. PhysicsStaffRenderHandler already did
        // this at its own call site; doing it here covers all of them (nesting stays correct).
        final LevelPoseProviderExtension poseProvider =
                level instanceof final LevelPoseProviderExtension extension ? extension : null;

        if (poseProvider != null) {
            poseProvider.sable$pushPoseSupplier(subLevel -> ((ClientSubLevel) subLevel).renderPose());
        }
        try {
            final Vec3 center = box.getCenter();
            final Vec3 global = Sable.HELPER.projectOutOfSubLevel(level, center);
            return box.move(global.x - center.x, global.y - center.y, global.z - center.z);
        } finally {
            if (poseProvider != null) {
                poseProvider.sable$popPoseSupplier();
            }
        }
    }

    public static boolean isAreaActuallyLoaded(final Level level, final BlockPos center, final int range) {
        if (Sable.HELPER.getContaining(level, center) != null) return true;

        // TODO: This should be common
        if (!level.isAreaLoaded(center, range)) { // 1.20.1: forge extension method lives directly on LevelReader
            return false;
        } else {
            if (level.isClientSide) {
                final int minY = center.getY() - range;
                final int maxY = center.getY() + range;
                if (maxY < level.getMinBuildHeight() || minY >= level.getMaxBuildHeight()) {
                    return false;
                }

                final int minX = center.getX() - range;
                final int minZ = center.getZ() - range;
                final int maxX = center.getX() + range;
                final int maxZ = center.getZ() + range;
                final int minChunkX = SectionPos.blockToSectionCoord(minX);
                final int maxChunkX = SectionPos.blockToSectionCoord(maxX);
                final int minChunkZ = SectionPos.blockToSectionCoord(minZ);
                final int maxChunkZ = SectionPos.blockToSectionCoord(maxZ);
                final ChunkSource chunkSource = level.getChunkSource();

                for(int chunkX = minChunkX; chunkX <= maxChunkX; ++chunkX) {
                    for(int chunkZ = minChunkZ; chunkZ <= maxChunkZ; ++chunkZ) {
                        if (!chunkSource.hasChunk(chunkX, chunkZ)) {
                            return false;
                        }
                    }
                }
            }

            return true;
        }
    }

}

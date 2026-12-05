package dev.eriksonn.aeronautics.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 1.20.1: {@code new ClipContext(..., CollisionContext.empty())} is 1.21+ — the 1.20.1 constructor
 * only accepts an {@link net.minecraft.world.entity.Entity} and NPEs on {@code null}. This helper
 * replicates vanilla {@code BlockGetter#clip} with {@link CollisionContext#empty()} so entity-less
 * raycasts keep their upstream semantics.
 */
public final class AeroRaycastUtil {

    private AeroRaycastUtil() {
    }

    public static BlockHitResult clipWithEmptyContext(final Level level, final Vec3 from, final Vec3 to,
                                                      final ClipContext.Block blockMode, final ClipContext.Fluid fluidMode) {
        return BlockGetter.traverseBlocks(from, to, null, (ctx, pos) -> {
            final BlockState blockState = level.getBlockState(pos);
            final FluidState fluidState = level.getFluidState(pos);
            final VoxelShape blockShape = blockMode.get(blockState, level, pos, CollisionContext.empty());
            final BlockHitResult blockHit = level.clipWithInteractionOverride(from, to, pos, blockShape, blockState);
            final VoxelShape fluidShape = fluidMode.canPick(fluidState) ? fluidState.getShape(level, pos) : Shapes.empty();
            final BlockHitResult fluidHit = fluidShape.clip(from, to, pos);
            final double blockDist = blockHit == null ? Double.MAX_VALUE : from.distanceToSqr(blockHit.getLocation());
            final double fluidDist = fluidHit == null ? Double.MAX_VALUE : from.distanceToSqr(fluidHit.getLocation());
            return blockDist <= fluidDist ? blockHit : fluidHit;
        }, ctx -> {
            final Vec3 diff = from.subtract(to);
            return BlockHitResult.miss(to, Direction.getNearest(diff.x, diff.y, diff.z), BlockPos.containing(to));
        });
    }
}

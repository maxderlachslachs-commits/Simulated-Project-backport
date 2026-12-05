package dev.ryanhcode.sable.forge.mixin.compatibility.create.behaviour_compatibility.block_breaking_behaviour;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.kinetics.base.BlockBreakingMovementBehaviour;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.forge.mixinhelper.compatibility.create.block_breakers.SubLevelBlockBreakingUtility;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps contraption block breakers (drills, saws, boreheads, roller-style addons) working across sub-levels.
 *
 * <p>Ported from upstream 2.0.5, commit "Make BlockBreakingMovementBehaviourMixin more robust". The old
 * approach compared the actor's current position against the block it is breaking, which fails the moment an
 * actor legitimately breaks something far from itself - a borehead clearing a 10x10 area would abort
 * constantly. Upstream instead records where the actor was <em>when it started breaking</em>
 * ({@code ProjectedPos}) and only cancels once the actor itself has travelled away from that origin.</p>
 *
 * <p>1.20.1 notes:</p>
 * <ul>
 *   <li>{@code NbtUtils.readBlockPos(CompoundTag, String)} returning an {@code Optional} is 1.21 API. On
 *       1.20.1 the single-argument overload reads the nested compound directly, which is the format Create
 *       6.0.8 writes with {@code NbtUtils.writeBlockPos}.</li>
 *   <li>Upstream stores {@code ProjectedPos} through catnip's {@code VecHelper.writeNBT}/{@code readNBT}.
 *       Those helpers moved packages across catnip versions, so the three doubles are written directly -
 *       same data, no dependency on a helper whose signature may drift.</li>
 * </ul>
 */
// 1.20.1: mod target class => remap=false at class level.
@Mixin(value = BlockBreakingMovementBehaviour.class, remap = false)
public abstract class BlockBreakingMovementBehaviourMixin implements MovementBehaviour {

    private static final String PROJECTED_POS = "SableProjectedPos";

    @Shadow
    public abstract boolean canBreak(Level world, BlockPos breakingPos, BlockState state);

    @WrapMethod(method = "visitNewPosition")
    public void sable$checkPosition(final MovementContext context, final BlockPos pos, final Operation<Void> original) {
        if (!context.stall) {
            original.call(context, pos);

            if (!context.stall) {
                final Vec3 localCenter = context.localPos.getCenter();
                final Vec3 sublevelLocalCenter = context.contraption.entity.toGlobalVector(localCenter, 1);
                final Vec3 subLevelLocalDir = context.rotation.apply(this.getActiveAreaOffset(context));

                final BlockPos breakingPosWSublevel = SubLevelBlockBreakingUtility.findBreakingPos(
                        (blockPos, state) -> this.canBreak(context.world, blockPos, state),
                        Sable.HELPER.getContaining(context.world, context.contraption.anchor),
                        context.world,
                        subLevelLocalDir,
                        sublevelLocalCenter,
                        pos
                );

                original.call(context, breakingPosWSublevel);
            }
        }

        // Only once we are actually committed to breaking something: remember where the actor stood, expressed
        // in the frame of whatever sub-level the TARGET block lives in, so the per-tick check below compares
        // like with like.
        if (context.stall && context.data.contains("BreakingPos")) {
            final Vector3d checkPos = JOMLConversion.toJOML(context.position);

            final SubLevel parentSublevel = Sable.HELPER.getContaining(context.world, context.position);
            if (parentSublevel != null) {
                parentSublevel.logicalPose().transformPosition(checkPos);
            }

            final BlockPos breakingPos = NbtUtils.readBlockPos(context.data.getCompound("BreakingPos"));
            final SubLevel targetSublevel = Sable.HELPER.getContaining(context.world, breakingPos);
            if (targetSublevel != null) {
                targetSublevel.logicalPose().transformPositionInverse(checkPos);
            }

            final CompoundTag projected = new CompoundTag();
            projected.putDouble("X", checkPos.x);
            projected.putDouble("Y", checkPos.y);
            projected.putDouble("Z", checkPos.z);
            context.data.put(PROJECTED_POS, projected);
        }
    }

    @Inject(method = "cancelStall", at = @At("TAIL"))
    public void sable$removeProjected(final MovementContext context, final CallbackInfo ci) {
        context.data.remove(PROJECTED_POS);
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    public void sable$testProjectedPosDist(final MovementContext context, final CallbackInfo ci) {
        final CompoundTag data = context.data;

        // Avoids having to inject at every place Create clears BreakingPos.
        if (!data.contains("BreakingPos")) {
            data.remove(PROJECTED_POS);
            return;
        }

        if (!data.contains(PROJECTED_POS)) {
            return;
        }

        final CompoundTag projectedTag = data.getCompound(PROJECTED_POS);
        final Vec3 projected = new Vec3(projectedTag.getDouble("X"), projectedTag.getDouble("Y"), projectedTag.getDouble("Z"));
        final Vec3 sublevelLocalCenter = context.contraption.entity.toGlobalVector(context.localPos.getCenter(), 1);

        if (Sable.HELPER.distanceSquaredWithSubLevels(context.world, projected, sublevelLocalCenter) > 2 * 2) {
            final BlockPos blockPos = data.contains("BreakingPos") ? NbtUtils.readBlockPos(data.getCompound("BreakingPos")) : null;

            data.remove("Progress");
            data.remove("TicksUntilNextProgress");
            data.remove("BreakingPos");
            data.remove("LastPos");
            data.remove("WaitingTicks");
            data.remove(PROJECTED_POS);

            context.stall = false;
            if (blockPos != null) {
                context.world.destroyBlockProgress(data.getInt("BreakerId"), blockPos, -1);
            }

            ci.cancel();
        }
    }
}

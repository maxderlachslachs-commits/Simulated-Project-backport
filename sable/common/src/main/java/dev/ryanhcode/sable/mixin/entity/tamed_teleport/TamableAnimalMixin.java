package dev.ryanhcode.sable.mixin.entity.tamed_teleport;

import net.minecraft.world.entity.TamableAnimal;
import org.spongepowered.asm.mixin.Mixin;

/**
 * DEFERRED for 1.20.1.
 *
 * The original mixin @WrapOperation-ed the {@code canTeleportTo(BlockPos)} call inside
 * {@code TamableAnimal.maybeTeleportTo(int, int, int)}. In 1.21 the tamed-pet "teleport to owner"
 * logic (the methods {@code maybeTeleportTo} and {@code canTeleportTo}) was pulled up onto
 * {@code TamableAnimal}. In 1.20.1 those methods do NOT exist on {@code TamableAnimal}; they live on
 * {@code net.minecraft.world.entity.ai.goal.FollowOwnerGoal} instead (verified via javap on the 1.20.1
 * merged jar: {@code FollowOwnerGoal.maybeTeleportTo(int,int,int)Z} and
 * {@code FollowOwnerGoal.canTeleportTo(BlockPos)Z}).
 *
 * A faithful 1.20.1 port therefore requires {@code @Mixin(FollowOwnerGoal.class)} with the
 * @WrapOperation target {@code Lnet/minecraft/world/entity/ai/goal/FollowOwnerGoal;canTeleportTo(Lnet/minecraft/core/BlockPos;)Z}.
 * However in {@code FollowOwnerGoal} the wrapped {@code instance} is the goal, not the animal, so the
 * body (which calls {@code instance.getOwner()}, {@code getBoundingBox()}, {@code blockPosition()},
 * {@code level()}) must be reworked to resolve the owning {@code TamableAnimal} through the goal's
 * private mob field (e.g. via an accessor mixin). That rework is out of scope here, so the sub-level
 * awareness of tamed-pet teleport-to-owner is disabled.
 *
 * This mixin is intentionally a no-op and has been removed from sable.mixins.json.
 */
@Mixin(TamableAnimal.class)
public class TamableAnimalMixin {
}

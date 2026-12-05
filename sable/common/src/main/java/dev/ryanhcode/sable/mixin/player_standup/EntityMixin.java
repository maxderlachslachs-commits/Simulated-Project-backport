package dev.ryanhcode.sable.mixin.player_standup;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.mixinhelpers.CanFallAtleastHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Standing up out of a crouch/swim pose must also account for blocks that live on a sub-level.
 *
 * <p>1.20.1: upstream targets {@code Player#canPlayerFitWithinBlocksAndEntitiesWhen(Pose)}, which does
 * not exist before 1.20.5 - the check has no player-specific method here. The identical decision is
 * made by {@code Entity#canEnterPose(Pose)} (SRG {@code m_20175_}), whose body is the single
 * {@code level().noCollision(this, getBoundingBoxForPose(pose).deflate(1.0E-7))} call that
 * {@code Player#updatePlayerPose} consults. Mixing in there is the faithful equivalent, so the target
 * moves from Player to Entity - hence the class name change from upstream's PlayerMixin.</p>
 *
 * <p>Because that method serves every entity and upstream only ever fixed players, the sub-level test
 * is gated on the entity actually being a player; everything else keeps vanilla behaviour exactly.</p>
 */
@Mixin(Entity.class)
public class EntityMixin {

    @WrapOperation(
            method = "canEnterPose",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;noCollision(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z"
            )
    )
    private boolean sable$noCollisionWithSubLevels(final Level instance, final Entity entity, final AABB aabb, final Operation<Boolean> original) {
        if (!original.call(instance, entity, aabb)) {
            return false;
        }

        if (!(entity instanceof Player)) {
            return true;
        }

        // If vanilla says no collision, also check sublevel blocks.
        // canFallAtleastWithSubLevels returns non-null when there IS a collision,
        // meaning the player does NOT fit -> return false.
        return CanFallAtleastHelper.canFallAtleastWithSubLevels(instance, aabb) == null;
    }
}

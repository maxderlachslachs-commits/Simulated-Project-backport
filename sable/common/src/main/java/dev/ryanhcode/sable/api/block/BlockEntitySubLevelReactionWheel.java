package dev.ryanhcode.sable.api.block;

import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyTypes;

/**
 * An interface for sub-classes of {@link net.minecraft.world.level.block.entity.BlockEntity} to provide angular momentum
 * when mounted on a sub-level.
 */
public interface BlockEntitySubLevelReactionWheel {
    /**
     * Get the angular velocity of this reaction wheel, in radians per second.
     * The total angular momentum given to the sublevel is this velocity scaled by {@link dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyTypes#INERTIA}
     * and by {@link dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyTypes#MASS}.
     *
     * @param angularVelocity Angular velocity to be set, using {@link org.joml.Vector3d#set(double, double, double)} or similar
     */
    void sable$getAngularVelocity(Vector3d angularVelocity);

    /**
     * The default block state getter for block entities
     * @return The block state for this block entity
     */
    // 1.20.1: renamed from the vanilla-colliding name — on Forge's SRG runtime an interface method
    // named like a vanilla BlockEntity member is NOT satisfied by the reobf-renamed vanilla
    // implementation (AbstractMethodError; NeoForge upstream runs mojmap and never hits this).
    BlockState reactionWheel$blockState();
}

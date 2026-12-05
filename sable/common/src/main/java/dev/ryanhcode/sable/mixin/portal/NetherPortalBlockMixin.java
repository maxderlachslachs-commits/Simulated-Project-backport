package dev.ryanhcode.sable.mixin.portal;

import net.minecraft.world.level.block.NetherPortalBlock;
import org.spongepowered.asm.mixin.Mixin;

/**
 * DEFERRED for 1.20.1.
 *
 * The original mixin @Redirect-ed the {@code WorldBorder.clampToBounds(DDD)} invocation inside
 * {@code NetherPortalBlock.getPortalDestination(ServerLevel, Entity, BlockPos)}. That method (and the
 * whole {@code Portal} interface / {@code DimensionTransition} return type) is a 1.21 portal-system
 * refactor and does NOT exist in 1.20.1 — {@code NetherPortalBlock} has no {@code getPortalDestination}
 * method here. As a result this mixin had no valid injection target and would fail to apply.
 *
 * In 1.20.1 the equivalent {@code WorldBorder.clampToBounds(DDD)} call for portal travel lives in
 * {@code Entity.findDimensionEntryPoint(ServerLevel)} (verified via javap on the 1.20.1 merged jar).
 * To restore the sub-level world-border clamping, this should be reimplemented as a
 * {@code @Mixin(Entity.class)} {@code @Redirect(method = "findDimensionEntryPoint", ...)} of that
 * {@code clampToBounds(DDD)} invocation, reading the entity via {@code (Entity)(Object) this} and the
 * scaling multiplier from the appropriate captured local. The core "portals on sub-levels" behaviour
 * is still provided by {@link EntityMixin#getRelativePortalPosition} which is unaffected.
 *
 * This mixin is intentionally a no-op and has been removed from sable.mixins.json.
 */
@Mixin(NetherPortalBlock.class)
public class NetherPortalBlockMixin {

    // 1.20.1: upstream 2.0.5 adds a @Redirect on Portal#getPortalDestination here (projecting the
    // entity out of its sub-level before clamping to the world border). That method does not exist on
    // 1.20.1 - javap on NetherPortalBlock shows no such member; the Portal interface is a 1.21 addition -
    // so the upstream hunk is deliberately not ported. See upstream commit "Fix nether portal linking
    // (#793): don't scale Y by dimension multiplier (#905)".
}

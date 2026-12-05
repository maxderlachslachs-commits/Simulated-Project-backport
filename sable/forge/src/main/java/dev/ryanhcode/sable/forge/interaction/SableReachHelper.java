package dev.ryanhcode.sable.forge.interaction;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;

/**
 * Shared sub-level-aware implementation of Forge's block reach check, used by the two reach mixins
 * ({@code ServerGamePacketListenerImplReachMixin} for place, {@code ServerPlayerGameModeReachMixin} for break).
 *
 * <p><b>Forge 47.4 computes the answer three times, not once.</b> Both handlers do:</p>
 *
 * <pre>
 * a  = testPlayerCanReach(pos)     // private helper; calls canReach at a site nothing redirects
 * b  = player.canReach(pos, 1.5)   // the call redirected into this class
 * ok = (a == b) ? player.canReachRaw(pos, 1.5) : b
 * </pre>
 *
 * <p>An earlier version of this comment claimed the {@code canReachRaw} sibling never needed patching,
 * reasoning that a sub-level block makes {@code a} and {@code b} disagree ({@code a} false, because plot
 * storage coords are ~1.28M blocks away) so the gate always accepts on {@code b}. That held only while
 * {@code Player#canReach} itself was left alone. Once
 * {@link dev.ryanhcode.sable.forge.mixin.interaction_distance.PlayerReachMixin} made the test itself
 * sub-level aware — which it must be, or mods calling it directly bypass the handlers entirely — the two
 * values started to <em>agree</em> on a ship, the decision fell through to {@code canReachRaw}, and ships
 * became unbreakable and unbuildable. That regression reached the user before the cause was understood.
 * All three halves have to stay together: this class, {@code PlayerReachMixin}, and the
 * {@code canReachRaw} wraps in both handler mixins.</p>
 *
 * <p>For a block outside a sub-level every path still delegates to Forge verbatim, so anti-cheat there is
 * unchanged. {@code canReachRaw} is not on the compile-time Forge API (it exists from 47.4 only), which is
 * why those wraps are {@code @WrapOperation} against a string target rather than a direct call.</p>
 *
 * <p>For the sub-level case we measure with {@link dev.ryanhcode.sable.ActiveSableCompanion#distanceSquaredWithSubLevels},
 * which projects both endpoints out of their sub-levels into shared world (visual) space, and compare against
 * Forge's own block-reach attribute ({@code getBlockReach()}) plus the caller's padding.</p>
 */
public final class SableReachHelper {

    private SableReachHelper() {
    }

    public static boolean canReach(final ServerPlayer player, final BlockPos pos, final double padding) {
        if (Sable.HELPER.getContaining(player.level(), pos) == null) {
            // Normal (non-sub-level) block: defer to Forge verbatim — anti-cheat unchanged.
            return player.canReach(pos, padding);
        }
        final double reach = player.getBlockReach() + padding;
        final double distSqr = Sable.HELPER.distanceSquaredWithSubLevels(
                player.level(), player.getEyePosition(), Vec3.atCenterOf(pos));
        return distSqr < reach * reach;
    }

    /**
     * The strict half of Forge 47.4's block gate.
     *
     * <p>Both {@code handleBlockBreakAction} and {@code handleUseItemOn} compute the reach answer twice —
     * once through {@code testPlayerCanReach}, which calls {@code canReach} at a call site we do not
     * redirect, and once through a direct {@code canReach} that we do. When the two <em>differ</em> the
     * mod-supplied answer wins; when they <em>agree</em> the decision falls to {@code canReachRaw}. That
     * asymmetry is what carried sub-level blocks before {@code Player#canReach} itself became sub-level
     * aware; now that it is, both halves agree and this third value decides, so it has to know about
     * sub-levels too or nothing on a ship can be broken or placed.</p>
     *
     * <p>Faithful to {@code canReachRaw}, not to {@code canReach}: it reads the block-reach attribute
     * directly, without the extra 0.5 that {@code getBlockReach()} grants in creative. Keeping that
     * distinction is the point — this is the value Forge treats as the one mods cannot inflate.</p>
     */
    public static boolean canReachRawSubLevel(final ServerPlayer player, final BlockPos pos, final double padding) {
        if (Sable.HELPER.getContaining(player.level(), pos) == null) {
            // Not a sub-level block: undecided here, the caller defers to Forge verbatim so the strict
            // check stays exactly as strict as it was. Returning false rather than calling canReachRaw
            // ourselves because that method only exists from Forge 47.4 and we compile against 47.1.
            return false;
        }

        final double reach = player.getAttributeValue(ForgeMod.BLOCK_REACH.get()) + padding;
        final double distSqr = Sable.HELPER.distanceSquaredWithSubLevels(
                player.level(), player.getEyePosition(), Vec3.atCenterOf(pos));

        return distSqr <= reach * reach;
    }

    /**
     * Sub-level-aware half of Forge's {@code ServerPlayer.canReach(Entity, double)} gate in
     * {@code ServerGamePacketListenerImpl.handleInteract}.
     *
     * <p>Returns {@code true} only when the target entity rides a sub-level (lives at plot storage coords) AND
     * its visual distance is within reach; in every other case returns {@code false} so the caller falls through
     * to Forge's original check — the exact shape of upstream 1.21's cancellable HEAD inject on
     * {@code Player.canInteractWithEntity} (only overrides to accept, never to reject; no blanket bypass).</p>
     *
     * <p>Distance semantics mirror Forge's {@code IForgePlayer.isCloseEnough} (AABB inflated by
     * {@code getPickRadius()}, measured to the eye, compared against {@code getEntityReach() + padding} squared)
     * and upstream Sable's {@code interaction_distance.PlayerMixin} (the eye is transformed INTO the sub-level's
     * local space with {@code logicalPose().transformPositionInverse} — the AABB is only axis-aligned in plot
     * space, so that is the space the point-to-box distance must be measured in).</p>
     */
    public static boolean canReachSubLevelEntity(final ServerPlayer player, final Entity target, final double padding) {
        final SubLevel subLevel = Sable.HELPER.getContaining(target);

        if (subLevel == null) {
            return false;
        }

        final double reach = player.getEntityReach() + padding;
        final Vec3 localEye = subLevel.logicalPose().transformPositionInverse(player.getEyePosition());
        final AABB aabb = target.getBoundingBox().inflate(target.getPickRadius());

        return aabb.distanceToSqr(localEye) < reach * reach;
    }
}

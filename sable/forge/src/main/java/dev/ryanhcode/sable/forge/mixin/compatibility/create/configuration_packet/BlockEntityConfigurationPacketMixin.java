package dev.ryanhcode.sable.forge.mixin.compatibility.create.configuration_packet;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.foundation.networking.BlockEntityConfigurationPacket;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Makes Create's server-side range check for block-configuration packets aware of sub-levels.
 *
 * <p><b>Why this matters more than it looks.</b> It is not only "settings do not save". Create's
 * {@code ValueSettingsInputHandler} <em>cancels</em> the vanilla right-click on any block carrying a value
 * settings behaviour and delivers the whole interaction - a short click included - as a
 * {@link BlockEntityConfigurationPacket}. That packet's handler starts with
 * {@code pos.closerThan(player.blockPosition(), maxRange())}. A block on a sub-level sits at its PLOT
 * position (~2.048e7) while the player stands in ordinary world coordinates, so the check is off by some
 * twenty-nine million and the packet is dropped with no log line. Net effect on a ship: right-clicking
 * Create machinery does nothing whatsoever.</p>
 *
 * <p><b>Why upstream does not need it.</b> Create on 1.21 calls
 * {@code player.canInteractWithBlock(pos, maxRange())}, which Sable patches in
 * {@code common/.../mixin/interaction_distance/PlayerMixin} to re-test inside the sub-level's own frame.
 * {@code Player#canInteractWithBlock} does not exist on 1.20.1 (it is 1.20.5+ API), so that mixin has no
 * target here, and the 1.20.1 Create backport open-codes the guard as a plain {@code Vec3i} comparison
 * with no hook at all. This restores the missing half at the point 1.20.1 actually performs the test.</p>
 *
 * <p>Same shape as {@code display_link/ClickToLinkBlockItemMixin}: project both points out of their
 * sub-levels and compare in world space, so behaviour away from a sub-level is identical to stock Create.</p>
 *
 * <p><b>History, so this is not removed again by mistake.</b> Rolled back once on 2026-08-27 on a reported
 * correlation with the Linked Typewriter breaking. Reinstated the same day: with it gone, right-click on
 * Create machinery on a ship is dead outright, and the typewriter carries no value settings behaviour
 * ({@code addBehaviours} is empty), so this packet path cannot reach it.</p>
 */
// 1.20.1: mod target class => remap=false; the @At target is vanilla and opts back in with remap=true.
// The check sits inside context.enqueueWork(...), i.e. in a synthetic lambda. Create is not a
// Forge-patched class, so the lambda name is stable as javac emitted it - verified against
// create-1.20.1-6.0.8-289.jar, which has exactly one lambda$handle$0 and one closerThan call inside it.
// Do NOT write the descriptor form: Mixin's annotation processor cannot resolve the nested $Context in it.
@Mixin(value = BlockEntityConfigurationPacket.class, remap = false)
public class BlockEntityConfigurationPacketMixin {

    @WrapOperation(
            method = "lambda$handle$0",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;closerThan(Lnet/minecraft/core/Vec3i;D)Z", remap = true))
    private boolean sable$accountForSubLevels(final BlockPos instance, final Vec3i pos, final double v, final Operation<Boolean> original, @Local final Level level) {
        return Sable.HELPER.distanceSquaredWithSubLevels(level,
                instance.getX() + 0.5, instance.getY() + 0.5, instance.getZ() + 0.5,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < v * v;
    }
}

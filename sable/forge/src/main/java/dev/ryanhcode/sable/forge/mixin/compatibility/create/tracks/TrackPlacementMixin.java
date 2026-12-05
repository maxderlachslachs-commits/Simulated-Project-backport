package dev.ryanhcode.sable.forge.mixin.compatibility.create.tracks;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.track.TrackPlacement;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Curve previews / placements started from a track inside a sub-level need the player's look
 * direction expressed in that sub-level's local space.
 */
// 1.20.1: Player#getLookAngle -> SRG m_20154_.
@Mixin(value = TrackPlacement.class, remap = false)
public class TrackPlacementMixin {

    @Redirect(method = "tryConnect", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;m_20154_()Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 sable$getLookAngle(final Player instance, @Local(argsOnly = true) final BlockPos blockPos) {
        final Level level = instance.level();
        final SubLevel subLevel = Sable.HELPER.getContaining(level, blockPos);

        Vec3 lookAngle = instance.getLookAngle();
        if (subLevel != null) {
            lookAngle = subLevel.logicalPose().transformNormalInverse(lookAngle);
        }

        return lookAngle;
    }

}

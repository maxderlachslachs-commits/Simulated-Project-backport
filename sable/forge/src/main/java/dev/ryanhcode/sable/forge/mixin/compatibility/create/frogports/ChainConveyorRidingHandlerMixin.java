package dev.ryanhcode.sable.forge.mixin.compatibility.create.frogports;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorRidingHandler;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Riding a chain conveyor that belongs to a ship: pull the target position out of the sub-level and
 * express the player's look direction in local space.
 */
// 1.20.1 SRG names (mod target, remap = false mixin):
//   Vec3#subtract(Vec3)Vec3        -> m_82546_ (ordinal 1 == targetPosition.subtract(playerPosition))
//   LocalPlayer#getLookAngle()Vec3 -> m_20154_
@Mixin(value = ChainConveyorRidingHandler.class, remap = false)
public class ChainConveyorRidingHandlerMixin {

    @Redirect(method = "clientTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;m_82546_(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;", ordinal = 1))
    private static Vec3 sable$fixDiff(final Vec3 targetPosition, final Vec3 playerPosition) {
        return JOMLConversion.toMojang(Sable.HELPER.projectOutOfSubLevel(Minecraft.getInstance().level, JOMLConversion.toJOML(targetPosition))
                .sub(playerPosition.x, playerPosition.y, playerPosition.z));
    }

    @Redirect(method = "updateTargetPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;m_20154_()Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 sable$fixLookAngle(final LocalPlayer instance, @Local(argsOnly = true) final ChainConveyorBlockEntity clbe) {
        final SubLevel subLevel = Sable.HELPER.getContaining(clbe);

        if (subLevel != null) {
            final Pose3dc pose = subLevel.logicalPose();
            final Vec3 lookAngle = instance.getLookAngle();
            return pose.transformNormalInverse(lookAngle);
        }

        return instance.getLookAngle();
    }

}

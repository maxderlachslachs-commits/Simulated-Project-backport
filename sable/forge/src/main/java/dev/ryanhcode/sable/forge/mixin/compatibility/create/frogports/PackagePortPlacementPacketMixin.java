package dev.ryanhcode.sable.forge.mixin.compatibility.create.frogports;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.packagePort.PackagePortPlacementPacket;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Makes the distance check done by Create's {@link PackagePortPlacementPacket} handling take
 * sub-levels into account.
 */
// 1.20.1: the Forge packet API is handle(NetworkEvent.Context) and the body is deferred into
// context.enqueueWork(...) -> the real code lives in the synthetic lambda$handle$0(Context).
// Vec3#closerThan(Position, D)Z -> SRG m_82509_. The ServerPlayer is a local there, not an argument.
@Mixin(value = PackagePortPlacementPacket.class, remap = false)
public class PackagePortPlacementPacketMixin {

    @Redirect(method = "lambda$handle$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;m_82509_(Lnet/minecraft/core/Position;D)Z"))
    private boolean sable$handle(final Vec3 instance, final Position position, final double d, @Local final ServerPlayer player) {
        return Sable.HELPER.distanceSquaredWithSubLevels(player.level(), instance, position.x(), position.y(), position.z()) < d * d;
    }

}

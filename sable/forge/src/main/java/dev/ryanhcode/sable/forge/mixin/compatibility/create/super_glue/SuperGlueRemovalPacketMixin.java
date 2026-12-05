package dev.ryanhcode.sable.forge.mixin.compatibility.create.super_glue;

import com.simibubi.create.content.contraptions.glue.SuperGlueRemovalPacket;
import dev.ryanhcode.sable.Sable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes the range check in Create's {@link SuperGlueRemovalPacket} handling to account for sub-levels.
 */
@Mixin(value = SuperGlueRemovalPacket.class, remap = false)
public class SuperGlueRemovalPacketMixin {

    // 1.20.1 (create 6.0.8): the distance check runs inside the enqueueWork lambda of
    // handle(NetworkEvent.Context) — lambda$handle$0 — not in handle itself (verified in the
    // runtime jar). ServerPlayer.distanceToSqr = m_20238_.
    @Redirect(method = "lambda$handle$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D", remap = true))
    private double sable$distanceSquared(final ServerPlayer instance, final Vec3 vec3) {
        return Sable.HELPER.distanceSquaredWithSubLevels(instance.level(), instance.position(), vec3);
    }
}

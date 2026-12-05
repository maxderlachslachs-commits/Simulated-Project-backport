package dev.ryanhcode.sable.forge.mixin.compatibility.create.tracks;

import com.simibubi.create.content.trains.track.CurvedTrackDestroyPacket;
import com.simibubi.create.content.trains.track.TrackBlockEntity;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Makes the range check of the curved-track destroy packet measure against the world-space position
 * of the track block entity rather than its sub-level local position.
 */
// 1.20.1: BlockEntity#getBlockPos -> SRG m_58899_ (mod-owned call site, so the SRG name is spelled out).
@Mixin(value = CurvedTrackDestroyPacket.class, remap = false)
public class CurvedTrackDestroyPacketMixin {

    @Redirect(method = "applySettings(Lnet/minecraft/server/level/ServerPlayer;Lcom/simibubi/create/content/trains/track/TrackBlockEntity;)V", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/trains/track/TrackBlockEntity;m_58899_()Lnet/minecraft/core/BlockPos;"))
    protected BlockPos sable$getWorldBlockPos(final TrackBlockEntity instance) {
        return BlockPos.containing(Sable.HELPER.projectOutOfSubLevel(instance.getLevel(), instance.getBlockPos().getCenter()));
    }

}

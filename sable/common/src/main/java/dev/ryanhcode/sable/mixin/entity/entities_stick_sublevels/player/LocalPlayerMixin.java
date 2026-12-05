package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels.player;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes the LOCAL player send its movement to the server in PLOT space while standing on a sub-level.
 *
 * <p>A sub-level's blocks live in a far-away plot region; the visible ship is a render of that plot transformed by
 * the physics pose. {@code LocalPlayer.sendPosition()} builds the {@code ServerboundMovePlayerPacket} each tick
 * from {@code getX/Y/Z()}. Before that read we temporarily swap the player's position field to the plot-local
 * position ({@code logicalPose().transformPositionInverse(pos)}) and restore it afterwards, so the packet carries
 * plot coordinates. The server's {@code ServerboundMovePlayerPacketMixin} then resolves the sub-level via
 * {@code getContaining(plotX, plotZ)} and sets server-side tracking — the piece that was missing in the backport,
 * so the server never knew the player stood on a sub-level (paddling, block interaction, and carry all depended on
 * it). Ported verbatim from upstream; 1.20.1 {@code sendPosition} still calls {@code getX()} at ordinal 0.</p>
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin extends Entity {

    @Unique
    private Vec3 sable$oldPos;

    public LocalPlayerMixin(final EntityType<?> pEntityType, final Level pLevel) {
        super(pEntityType, pLevel);
    }

    @Inject(method = "sendPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getX()D", ordinal = 0, shift = At.Shift.BEFORE))
    private void sable$preSendPosition(final CallbackInfo ci) {
        this.sable$oldPos = null;

        final SubLevel trackingSubLevel = Sable.HELPER.getTrackingSubLevel(this);
        if (trackingSubLevel != null && !trackingSubLevel.isRemoved()) {
            final Vec3 pos = this.position();
            this.sable$oldPos = new Vec3(pos.x, pos.y, pos.z);

            final Vec3 localPosition = trackingSubLevel.logicalPose().transformPositionInverse(pos);
            ((EntityMovementExtension) this).sable$setPosField(localPosition);
        }
    }

    @Inject(method = "sendPosition", at = @At(value = "RETURN"))
    private void sable$postSendPosition(final CallbackInfo ci) {
        if (this.sable$oldPos != null) {
            ((EntityMovementExtension) this).sable$setPosField(this.sable$oldPos);
            this.sable$oldPos = null;
        }
    }
}

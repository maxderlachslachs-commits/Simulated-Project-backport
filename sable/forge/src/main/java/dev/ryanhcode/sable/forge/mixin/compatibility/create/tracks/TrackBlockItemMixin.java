package dev.ryanhcode.sable.forge.mixin.compatibility.create.tracks;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.track.TrackBlockItem;
import com.simibubi.create.content.trains.track.TrackTargetingBlockItem;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Track (and track-target) items derive the placement direction from the player's look vector; on a
 * sub-level that vector has to be pulled back into local space first.
 */
// 1.20.1: Item#useOn -> SRG m_6225_, Player#getLookAngle -> SRG m_20154_ (mod-owned overrides,
// so the refmap cannot resolve them from a remap = false mixin).
@Mixin(value = { TrackBlockItem.class, TrackTargetingBlockItem.class }, remap = false)
public class TrackBlockItemMixin {

    @Redirect(method = "m_6225_", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;m_20154_()Lnet/minecraft/world/phys/Vec3;"))
    public Vec3 sable$getLookAngle(final Player instance, @Local(argsOnly = true) final UseOnContext context) {
        final Level level = context.getLevel();
        final BlockPos clickedPos = context.getClickedPos();
        final SubLevel subLevel = Sable.HELPER.getContaining(level, clickedPos);

        Vec3 lookAngle = instance.getLookAngle();
        if (subLevel != null) {
            lookAngle = subLevel.logicalPose().transformNormalInverse(lookAngle);
        }

        return lookAngle;
    }

}

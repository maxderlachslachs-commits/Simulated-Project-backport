package dev.ryanhcode.sable.forge.mixin.compatibility.create.vertical_gearbox;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.gearbox.VerticalGearboxItem;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes vertical gearbox placement direction
 */
// 1.20.1: BlockItem#updateCustomBlockEntityTag -> SRG m_7274_.
@Mixin(value = VerticalGearboxItem.class, remap = false)
public class VerticalGearboxItemMixin {

    @Redirect(method = "m_7274_", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getDirection()Lnet/minecraft/core/Direction;", remap = true))
    private Direction sable$getDirection(final Player player, @Local(argsOnly = true) final BlockPos pos, @Local(argsOnly = true) final Level level) {
        final SubLevel subLevel = Sable.HELPER.getContaining(level, pos);

        if (subLevel != null) {
            SubLevelHelper.pushEntityLocal(subLevel, player);
            final Direction dir = player.getDirection();
            SubLevelHelper.popEntityLocal(subLevel, player);

            return dir;
        }

        return player.getDirection();
    }
}

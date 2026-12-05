package dev.ryanhcode.sable.forge.mixin.compatibility.create.display_link;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.redstone.displayLink.ClickToLinkBlockItem;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 1.20.1: Item#useOn is SRG m_6225_ on this mod target class.
@Mixin(value = ClickToLinkBlockItem.class, remap = false)
public class ClickToLinkBlockItemMixin {

    @WrapOperation(method = "m_6225_", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;closerThan(Lnet/minecraft/core/Vec3i;D)Z", remap = true))
    public boolean sable$accountForSubLevels(final BlockPos instance, final Vec3i pos, final double v, final Operation<Boolean> original, @Local final Level level) {
        return Sable.HELPER.distanceSquaredWithSubLevels(level, instance.getX() + 0.5, instance.getY() + 0.5, instance.getZ() + 0.5, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < v * v;
    }
}

package dev.simulated_team.simulated.neoforge.mixin.harvesters;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ryanhcode.sable.forge.mixinhelper.compatibility.create.harvester.HarvesterTicker;
import dev.simulated_team.simulated.content.blocks.auger_shaft.BlockHarvester;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;

// Ported verbatim from simulated/neoforge .../mixin/harvesters/SableHarvesterTickerMixin.java lines 13-25.
// 1.20.1: the sable backport keeps this helper under dev.ryanhcode.sable.forge.* (upstream: .neoforge.*),
// and remap = false is required because Forge 1.20.1 runs on SRG names while the target is a mod class
// with no obfuscation mapping (same treatment as sable's own HarvesterBlockEntityUsageMixin line 16).
@Mixin(value = HarvesterTicker.class, remap = false)
public class SableHarvesterTickerMixin {

    @WrapMethod(method = "dropItem")
    private static void deferDrop(final Level level, ItemStack dropped, final BlockPos sable$selfPos, final Operation<Void> original) {
        final BlockEntity be = level.getBlockEntity(sable$selfPos);
        if (be instanceof final BlockHarvester bh) {
            dropped = bh.depositItemStack(sable$selfPos, dropped);
            if (!dropped.isEmpty()) {
                original.call(level, dropped, sable$selfPos);
            }
        }
    }

}

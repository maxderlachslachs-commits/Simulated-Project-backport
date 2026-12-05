package dev.ryanhcode.sable.forge.mixin.compatibility.create.airflow;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets fan processing recipes see blocks (lava/water/fire/…) that live on a sub-level.
 */
// 1.20.1: upstream wraps FanProcessingType#getAt directly, but that is a STATIC INTERFACE method and
// Mixin 0.8.5 (shipped by Forge 1.20.1) cannot inject into interfaces. create 6.0.8 only calls
// getAt from AirCurrent (2 call sites: rebuild + getTypeAt), so the call sites are wrapped instead -
// behaviourally identical.
@Mixin(value = AirCurrent.class, remap = false)
public class FanProcessingTypeMixin {

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;getAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Lcom/simibubi/create/content/kinetics/fan/processing/FanProcessingType;"))
    private static FanProcessingType sable$getAtIncludingSubLevels(final Level level, final BlockPos pos, final Operation<FanProcessingType> original) {
        if (level == null) {
            return original.call(level, pos);
        }

        final ActiveSableCompanion helper = Sable.HELPER;
        return helper.runIncludingSubLevels(level, pos.getCenter(), true, helper.getContaining(level, pos),
                (subLevel, relativePos) -> original.call(level, relativePos));
    }
}

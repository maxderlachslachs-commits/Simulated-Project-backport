package dev.ryanhcode.sable.forge.mixin.compatibility.create.inventory_manipulation;

import com.simibubi.create.foundation.blockEntity.behaviour.inventory.CapManipulationBehaviourBase;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// 1.20.1: Create 6.0.8 declares this field as a GUAVA Predicate (6.0.10 migrated to
// java.util.function). @Shadow matches by name AND descriptor, so the wrong Predicate
// aborts mixin application at load. Guava's Predicate extends the java.util one, so .test() still works.
import com.google.common.base.Predicate;

// 1.20.1: Forge's capability model differs from NeoForge's. create 6.0.8 resolves the capability
// straight off the BlockEntity it just looked up (invBE.getCapability(cap[, side])), so redirecting
// Level#getBlockEntity to a sub-level-aware lookup is sufficient - upstream's second redirect
// (Level#getCapability(BlockCapability, BlockPos, ctx)) has no equivalent here and is not needed.
@Mixin(value = CapManipulationBehaviourBase.class, remap = false)
public class CapManipulationBehaviourBaseMixin {

    @Shadow
    protected Predicate<BlockEntity> filter;

    @Redirect(method = "findNewCapability", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;", remap = true))
    public BlockEntity sable$findNewCapOnSubLevel(final Level level, final BlockPos blockPos) {
        final ActiveSableCompanion helper = Sable.HELPER;
        return helper.runIncludingSubLevels(level, blockPos.getCenter(), true, helper.getContaining(level, blockPos), (subLevel, internalPos) -> {
            final BlockEntity caughtBE = level.getBlockEntity(internalPos);
            if (caughtBE != null && this.filter.test(caughtBE)) {
                return caughtBE;
            }

            return null;
        });
    }
}

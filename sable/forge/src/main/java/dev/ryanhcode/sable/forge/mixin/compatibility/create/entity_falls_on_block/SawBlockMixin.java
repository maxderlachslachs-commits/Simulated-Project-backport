package dev.ryanhcode.sable.forge.mixin.compatibility.create.entity_falls_on_block;

import com.simibubi.create.content.kinetics.saw.SawBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// 1.20.1: updateEntityAfterFallOn -> SRG m_5548_.
@Mixin(value = SawBlock.class, remap = false)
public class SawBlockMixin {

    @Redirect(method = "m_5548_", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;blockPosition()Lnet/minecraft/core/BlockPos;", remap = true))
    private BlockPos sable$updateEntityAfterFallOn(final Entity instance) {
        return instance.getOnPos();
    }

}

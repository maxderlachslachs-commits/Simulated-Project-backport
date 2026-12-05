package dev.ryanhcode.sable.forge.mixin.compatibility.create.sticker;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.contraptions.Contraption;
import dev.ryanhcode.sable.forge.mixinterface.compatibility.create.StickerBlockEntityExtension;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Ported from upstream 2.0.5. Lets a sticker drop its physics constraint before Create serialises it into
 * a contraption, otherwise the contraption carries constraint data for blocks that no longer exist.
 *
 * <p>1.20.1: {@code Contraption#getBlockEntityNBT} calls {@code saveWithFullMetadata()} with no
 * {@code HolderLookup.Provider} - verified against Create 1.20.1-6.0.8 sources - so both the wrapped call
 * and {@code sable$saveToContraption} lose that parameter.</p>
 */
// 1.20.1: mod target class => remap=false; the @At target is vanilla and opts back in with remap=true.
@Mixin(value = Contraption.class, remap = false)
public class ContraptionMixin {

    @WrapOperation(method = "getBlockEntityNBT", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntity;saveWithFullMetadata()Lnet/minecraft/nbt/CompoundTag;", remap = true))
    private CompoundTag sable$saveStickerNBT(final BlockEntity instance, final Operation<CompoundTag> original) {
        if (instance instanceof final StickerBlockEntityExtension extension) {
            extension.sable$saveToContraption();
        }

        return original.call(instance);
    }
}

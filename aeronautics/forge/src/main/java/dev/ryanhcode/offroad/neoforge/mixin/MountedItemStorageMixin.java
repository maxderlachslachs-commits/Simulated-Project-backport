package dev.ryanhcode.offroad.neoforge.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorage;
import com.simibubi.create.content.contraptions.Contraption;
import dev.ryanhcode.offroad.content.contraptions.borehead_contraption.BoreheadBearingContraption;
import dev.ryanhcode.offroad.neoforge.mixin_helpers.WrappedWrappedMountedItemStorage;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
// 1.20.1: net.neoforged.neoforge.items -> net.minecraftforge.items.
import net.minecraftforge.items.IItemHandlerModifiable;
import org.spongepowered.asm.mixin.Mixin;

import java.lang.ref.WeakReference;

@Mixin(MountedItemStorage.class)
public class MountedItemStorageMixin {

    // 1.20.1: mod-class mixin target - remap=false (mod names identical in dev/prod)
    @WrapMethod(method = "getHandlerForMenu", remap = false)
    public IItemHandlerModifiable offroad$wrapHandler(final StructureTemplate.StructureBlockInfo info, final Contraption contraption, final Operation<IItemHandlerModifiable> original) {
        final IItemHandlerModifiable originalCall = original.call(info, contraption);
        if (contraption instanceof BoreheadBearingContraption && originalCall != null) {
            return new WrappedWrappedMountedItemStorage(new WeakReference<>(contraption), originalCall);
        }

        return originalCall;
    }

}

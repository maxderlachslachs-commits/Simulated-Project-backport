package dev.ryanhcode.sable.forge.mixin.compatibility.flywheel;

import dev.engine_room.flywheel.backend.engine.indirect.MatrixBuffer;
import dev.ryanhcode.sable.forge.compatibility.flywheel.SableFlywheelMatrixBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// 1.20.1: upstream's @Debug(export = true) dropped for the production backport.
@Mixin(value = MatrixBuffer.class, remap = false)
public class MatrixBufferMixin {

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Ldev/engine_room/flywheel/backend/engine/indirect/ResizableStorageArray;<init>(J)V"), index = 0)
    private long sable$overrideMatrixSize(final long stride) {
        return SableFlywheelMatrixBuffer.INFO_SIZE_BYTES;
    }

}

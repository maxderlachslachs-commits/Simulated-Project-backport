package dev.eriksonn.aeronautics.mixin.sable_hooks;

import dev.eriksonn.aeronautics.events.AeronauticsCommonEvents;
import dev.ryanhcode.sable.SableCommonEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SableCommonEvents.class)
public class SableCommonEventsMixin {

    // 1.20.1: mod-class target (sable) - not remapped.
    @Inject(method = "handleBlockChange", at = @At("HEAD"), remap = false)
    private static void onBlockChange(final ServerLevel level,
                                      final LevelChunk chunk,
                                      final int x,
                                      final int y,
                                      final int z,
                                      final BlockState oldState,
                                      final BlockState newState,
                                      final CallbackInfo ci) {
        AeronauticsCommonEvents.onBlockModifiedEvent(level, new BlockPos(x, y, z), oldState, newState);
    }

}

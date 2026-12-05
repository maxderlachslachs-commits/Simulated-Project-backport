package dev.ryanhcode.sable.mixin.plot.lighting;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Handles client receipt of plot-chunk LIGHT data so plot blocks aren't pitch-black / culled.
 *
 * <p>Ported verbatim from the 1.21.1 original; the target call
 * {@code ClientLevel.queueLightUpdate(Runnable)} inside {@code handleLevelChunkWithLight}
 * exists unchanged in 1.20.1.
 */
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {

    @WrapOperation(method = "handleLevelChunkWithLight", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;queueLightUpdate(Ljava/lang/Runnable;)V"))
    private void sable$queueLightData(final ClientLevel instance, final Runnable task, final Operation<Void> original, @Local(argsOnly = true) final ClientboundLevelChunkWithLightPacket packet) {
        final ClientSubLevelContainer container = SubLevelContainer.getContainer(instance);

        if (container != null && container.inBounds(packet.getX(), packet.getZ())) {
            task.run();
            instance.getLightEngine().runLightUpdates();
            return;
        }

        original.call(instance, task);
    }

}

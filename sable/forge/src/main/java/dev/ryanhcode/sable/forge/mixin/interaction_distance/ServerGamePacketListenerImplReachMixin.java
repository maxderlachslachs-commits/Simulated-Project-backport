package dev.ryanhcode.sable.forge.mixin.interaction_distance;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.forge.interaction.SableReachHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Sub-level interaction reach — PLACE side (Forge 1.20.1).
 *
 * <p>Forge rewrote {@code handleUseItemOn}'s reach gate to {@code ServerPlayer.canReach} (its reach-attribute
 * API; the analogue of 1.21's {@code Player.canInteractWithBlock}). We redirect that call through
 * {@link SableReachHelper} so a block targeted on a contraption (stored far away in a plot region) is judged by
 * its visual distance, while normal blocks delegate to Forge unchanged. See {@link SableReachHelper} for why
 * the untouched {@code canReachRaw} sibling does not also need patching.</p>
 */
@Mixin(ServerGamePacketListenerImpl.class)
public class ServerGamePacketListenerImplReachMixin {

    @Redirect(
            method = "handleUseItemOn",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;canReach(Lnet/minecraft/core/BlockPos;D)Z", remap = false)
    )
    private boolean sable$canReach(final ServerPlayer player, final BlockPos pos, final double padding) {
        return SableReachHelper.canReach(player, pos, padding);
    }

    // 1.20.1: the second half of Forge 47.4's gate. When testPlayerCanReach and the redirected canReach
    // agree, the handler defers to canReachRaw — so once Player#canReach knows about sub-levels, this one
    // has to as well, or a ship block fails here after passing both of the others.
    // WrapOperation, not Redirect: canReachRaw only exists from Forge 47.4 and this compiles against
    // 47.1, so the fallback goes through the Operation rather than naming the method in Java.
    @WrapOperation(
            method = "handleUseItemOn",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;canReachRaw(Lnet/minecraft/core/BlockPos;D)Z", remap = false)
    )
    private boolean sable$canReachRaw(final ServerPlayer player, final BlockPos pos, final double padding, final Operation<Boolean> original) {
        if (SableReachHelper.canReachRawSubLevel(player, pos, padding)) {
            return true;
        }

        return original.call(player, pos, padding);
    }
}

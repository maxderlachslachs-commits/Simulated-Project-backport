package dev.simulated_team.simulated.network.packets;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.util.Observable;
import foundry.veil.api.network.handler.ServerPacketContext;
import io.netty.buffer.ByteBuf;
// 1.20.1: StreamCodec/CustomPacketPayload are 1.20.5+ types; use the sable net121 compat shims.
import dev.ryanhcode.compat.net121.VanillaStreamCodecs;
import dev.ryanhcode.compat.net121.codec.StreamCodec;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

public record BlockEntityObservedPacket(BlockPos pos) implements CustomPacketPayload {

    public static Type<BlockEntityObservedPacket> TYPE = new Type<>(Simulated.path("be_observed"));
    // 1.20.1: BlockPos.STREAM_CODEC does not exist; compat constant matches its wire shape.
    public static StreamCodec<ByteBuf, BlockEntityObservedPacket> CODEC = VanillaStreamCodecs.BLOCK_POS.map(BlockEntityObservedPacket::new, BlockEntityObservedPacket::pos);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final ServerPacketContext context) {
        final Level level = context.level();
        final ServerPlayer player = context.player();

        // More than 4 blocks + interaction range is way too far to observe a block
        // 1.20.1: Player.canInteractWithBlock is 1.20.5+ (entity attribute based). Reproduce its check
        // with the pre-attribute default block interaction range of 4.5.
        final double reach = 4.5 + 4.0;
        if (!(new AABB(this.pos).distanceToSqr(player.getEyePosition()) < reach * reach)) {
            return;
        }

        if (level.getBlockEntity(this.pos) instanceof final Observable observable) {
            observable.onObserved(player);
        }
    }
}

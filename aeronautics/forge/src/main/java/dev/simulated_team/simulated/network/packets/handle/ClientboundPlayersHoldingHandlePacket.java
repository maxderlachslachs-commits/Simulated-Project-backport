package dev.simulated_team.simulated.network.packets.handle;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.handle.PlayerHoldingHandleRenderer;
import foundry.veil.api.network.handler.ClientPacketContext;
import io.netty.buffer.ByteBuf;
// 1.20.1: StreamCodec/ByteBufCodecs/CustomPacketPayload (and UUIDUtil.STREAM_CODEC) are 1.20.5+
// APIs; use the sable net121 compat shims.
import dev.ryanhcode.compat.net121.VanillaStreamCodecs;
import dev.ryanhcode.compat.net121.codec.ByteBufCodecs;
import dev.ryanhcode.compat.net121.codec.StreamCodec;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;

import java.util.Collection;
import java.util.HashSet;
import java.util.UUID;

public record ClientboundPlayersHoldingHandlePacket(Collection<UUID> uuids) implements CustomPacketPayload {
	public static Type<ClientboundPlayersHoldingHandlePacket> TYPE = new Type<>(Simulated.path("players_holding_handles"));
	public static final StreamCodec<ByteBuf, ClientboundPlayersHoldingHandlePacket> CODEC = StreamCodec.composite(
		ByteBufCodecs.collection(HashSet::new, VanillaStreamCodecs.UUID), ClientboundPlayersHoldingHandlePacket::uuids,
	    ClientboundPlayersHoldingHandlePacket::new
	);

	public void handle(final ClientPacketContext context) {
		PlayerHoldingHandleRenderer.updatePlayerList(this.uuids);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

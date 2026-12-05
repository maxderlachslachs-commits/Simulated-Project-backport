package dev.ryanhcode.sable.network.packets.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import dev.ryanhcode.compat.net121.RegistryFriendlyByteBuf;
import dev.ryanhcode.compat.net121.codec.StreamCodec;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;

public record ClientboundEnterGizmoPacket() implements SableTCPPacket {

    public static final Type<ClientboundEnterGizmoPacket> TYPE = new Type<>(Sable.sablePath("enter_gizmo_mode"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundEnterGizmoPacket> CODEC = StreamCodec.of((buf, value) -> value.write(buf), ClientboundEnterGizmoPacket::read);

    private static ClientboundEnterGizmoPacket read(final FriendlyByteBuf buf) {
        return new ClientboundEnterGizmoPacket();
    }

    private void write(final FriendlyByteBuf buf) {

    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void handle(final PacketContext context) {
        // TODO Phase2-render: client gizmo handler removed (SableClient gone)
    }
}
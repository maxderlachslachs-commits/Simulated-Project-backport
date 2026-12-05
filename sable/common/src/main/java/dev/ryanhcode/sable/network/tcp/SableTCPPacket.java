package dev.ryanhcode.sable.network.tcp;

import foundry.veil.api.network.handler.PacketContext;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;

public interface SableTCPPacket extends CustomPacketPayload {

    void handle(PacketContext context);
}

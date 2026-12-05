package foundry.veil.forge.network;

import foundry.veil.api.network.handler.ClientPacketContext;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;
import net.minecraftforge.network.NetworkEvent;

/**
 * Client-only context creation. Loaded lazily from {@link ForgeContexts} so the
 * client classes ({@link Minecraft}, {@link LocalPlayer}) are not classloaded on
 * a dedicated server.
 */
final class ClientContexts {

    private ClientContexts() {
    }

    static PacketContext create(NetworkEvent.Context forge) {
        return new ClientContext();
    }

    private record ClientContext() implements ClientPacketContext {
        @Override
        public Minecraft client() {
            return Minecraft.getInstance();
        }

        @Override
        public LocalPlayer player() {
            return Minecraft.getInstance().player;
        }

        @Override
        public void sendPacket(CustomPacketPayload payload) {
            foundry.veil.api.network.VeilPacketManager.server().sendPacket(payload);
        }

        @Override
        public void disconnect(Component disconnectReason) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getConnection() != null) {
                mc.getConnection().getConnection().disconnect(disconnectReason);
            }
        }
    }
}

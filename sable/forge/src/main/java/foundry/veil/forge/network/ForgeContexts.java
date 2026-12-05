package foundry.veil.forge.network;

import foundry.veil.api.network.handler.PacketContext;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.network.chat.Component;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

/**
 * Builds the side-specific {@link PacketContext} from a Forge
 * {@link NetworkEvent.Context}.
 *
 * <p>Client context creation is delegated to {@link ClientContexts} so the
 * client-only classes are not loaded on a dedicated server.</p>
 */
final class ForgeContexts {

    private ForgeContexts() {
    }

    static PacketContext create(NetworkDirection direction, NetworkEvent.Context ctx) {
        return direction == NetworkDirection.PLAY_TO_SERVER
                ? new ServerContext(ctx)
                : ClientContexts.create(ctx);
    }

    /** Serverbound context: the sending player and their level. */
    private record ServerContext(NetworkEvent.Context forge) implements ServerPacketContext {
        @Override
        public ServerPlayer player() {
            ServerPlayer sender = this.forge.getSender();
            if (sender == null) {
                throw new IllegalStateException("Serverbound packet had no sender");
            }
            return sender;
        }

        @Override
        public void sendPacket(CustomPacketPayload payload) {
            foundry.veil.api.network.VeilPacketManager.player(this.player()).sendPacket(payload);
        }

        @Override
        public void disconnect(Component disconnectReason) {
            this.player().connection.disconnect(disconnectReason);
        }
    }
}

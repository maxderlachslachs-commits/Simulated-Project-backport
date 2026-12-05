package foundry.veil.api.network.handler;

import net.minecraft.network.chat.Component;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Backport shim for {@code foundry.veil.api.network.handler.PacketContext}.
 *
 * <p>The handling context passed to a packet's {@code handle(...)} method. The
 * base type is what the lodestone packet and several others receive; the
 * server/client subtypes narrow {@link #player()}.</p>
 *
 * <p>Observed call-site surface (Sable + Aeronautics):</p>
 * <ul>
 *     <li>{@link #player()} — cast to {@code ServerPlayer}/{@code LocalPlayer} or used as base {@link Player}.</li>
 *     <li>{@link #level()} — cast to {@code ServerLevel}/{@code ClientLevel}; also used via
 *         {@code .registryAccess()}.</li>
 *     <li>{@link #disconnect(Component)} — validation failure (e.g. {@code PhysicsStaffActionPacket}).</li>
 * </ul>
 *
 * <p>NOTE: {@link CustomPacketPayload} is a Minecraft 1.21 type and does not exist
 * in vanilla 1.20.1; it (and {@code StreamCodec}/{@code RegistryFriendlyByteBuf})
 * must be supplied by a separate MC-compat shim — see the backport report.</p>
 */
public interface PacketContext {

    /**
     * @return the player associated with this packet, or {@code null} if none
     */
    @Nullable
    Player player();

    /**
     * @return the level of {@link #player()}, or {@code null} if no player
     */
    @Nullable
    default Level level() {
        Player player = this.player();
        return player == null ? null : player.level();
    }

    /**
     * Sends a reply payload back along this connection.
     *
     * @param payload the payload to send
     */
    void sendPacket(CustomPacketPayload payload);

    /**
     * Disconnects the associated connection with the given reason. On the server
     * this kicks the player; on the client it disconnects from the server.
     *
     * @param disconnectReason the reason shown to the user
     */
    void disconnect(Component disconnectReason);
}

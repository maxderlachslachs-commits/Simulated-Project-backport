package foundry.veil.api.network.handler;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

/**
 * Backport shim for {@code foundry.veil.api.network.handler.ServerPacketContext}.
 *
 * <p>Context for serverbound packets. Narrows {@link #player()} to a non-null
 * {@link ServerPlayer} (the sending player).</p>
 *
 * <p>Observed call-site surface: {@code .player()} (returns {@link ServerPlayer}),
 * inherited {@code .level()} and {@code .disconnect(...)}.</p>
 */
public interface ServerPacketContext extends PacketContext {

    @Override
    @NotNull
    ServerPlayer player();

    /**
     * @return the server this packet was received on
     */
    default MinecraftServer server() {
        return this.player().getServer();
    }
}

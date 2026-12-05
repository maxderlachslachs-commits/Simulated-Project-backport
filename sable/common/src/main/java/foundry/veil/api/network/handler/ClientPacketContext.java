package foundry.veil.api.network.handler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Backport shim for {@code foundry.veil.api.network.handler.ClientPacketContext}.
 *
 * <p>Context for clientbound packets handled on the client. Narrows
 * {@link #player()} to {@link LocalPlayer}.</p>
 *
 * <p>Observed call-site surface: {@code .player()} (returns {@link LocalPlayer}),
 * inherited {@code .level()} (cast to {@code ClientLevel}) and {@code .disconnect(...)}.</p>
 */
public interface ClientPacketContext extends PacketContext {

    /**
     * @return the local client instance
     */
    Minecraft client();

    @Override
    @Nullable
    LocalPlayer player();
}

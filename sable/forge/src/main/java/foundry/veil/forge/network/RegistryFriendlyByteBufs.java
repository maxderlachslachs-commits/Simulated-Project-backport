package foundry.veil.forge.network;

import net.minecraft.network.FriendlyByteBuf;
import dev.ryanhcode.compat.net121.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.server.ServerLifecycleHooks;

/**
 * Bridges a Forge {@link FriendlyByteBuf} (what {@code SimpleChannel} hands the
 * encoder/decoder) to the Minecraft 1.21-style {@link RegistryFriendlyByteBuf}
 * that the payload {@code StreamCodec}s expect.
 *
 * <p>{@link RegistryFriendlyByteBuf} is supplied by the MC-compat shim (it does
 * not exist in vanilla 1.20.1). This helper assumes that shim exposes a static
 * {@code RegistryFriendlyByteBuf.decorate(ByteBuf, RegistryAccess)} or a
 * compatible constructor. Adjust the single line below to match the actual shim
 * surface once it lands.</p>
 */
final class RegistryFriendlyByteBufs {

    private RegistryFriendlyByteBufs() {
    }

    static RegistryFriendlyByteBuf wrap(FriendlyByteBuf buf) {
        if (buf instanceof RegistryFriendlyByteBuf registryBuf) {
            return registryBuf;
        }
        // MC-compat shim entry point. The registry access is required for codecs
        // that read/write holder-backed values. We use the server's access when
        // available; on the client the connection-level access is wired by the
        // shim. See report risk note R-NET-3.
        return new RegistryFriendlyByteBuf(buf, registryAccess());
    }

    private static net.minecraft.core.RegistryAccess registryAccess() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            return server.registryAccess();
        }
        // Client side: defer to the compat shim's client-access provider.
        return ClientRegistryAccess.get();
    }
}

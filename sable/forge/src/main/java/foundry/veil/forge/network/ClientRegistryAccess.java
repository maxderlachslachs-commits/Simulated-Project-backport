package foundry.veil.forge.network;

import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;

/**
 * Client-only {@link RegistryAccess} provider, used when decoding clientbound
 * packets. Isolated so the client class is not loaded server-side.
 */
final class ClientRegistryAccess {

    private ClientRegistryAccess() {
    }

    static RegistryAccess get() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() != null) {
            return mc.getConnection().registryAccess();
        }
        return RegistryAccess.EMPTY;
    }
}

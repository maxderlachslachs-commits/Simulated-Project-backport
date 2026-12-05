package foundry.veil.forge.platform.registry;

import foundry.veil.platform.registry.RegistrationProvider;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/**
 * ServiceLoader-registered {@link RegistrationProvider.Factory} for Forge 1.20.1.
 *
 * <p>Registered via {@code META-INF/services/foundry.veil.platform.registry.RegistrationProvider$Factory}.</p>
 */
public final class ForgeRegistrationFactory implements RegistrationProvider.Factory {

    @Override
    public <T> RegistrationProvider<T> create(ResourceKey<? extends Registry<T>> resourceKey, String modId) {
        return ForgeRegistrationProvider.ofKey(resourceKey, modId);
    }

    @Override
    public <T> RegistrationProvider<T> create(Registry<T> registry, String modId) {
        return ForgeRegistrationProvider.ofRegistry(registry, modId);
    }
}

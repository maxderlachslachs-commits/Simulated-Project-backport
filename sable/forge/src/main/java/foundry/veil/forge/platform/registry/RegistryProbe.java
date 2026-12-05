package foundry.veil.forge.platform.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryManager;

/**
 * Small helper to determine whether a registry key already corresponds to an
 * existing registry (vanilla or Forge), and to look up the live {@link Registry}
 * instance for {@code asVanillaRegistry()}.
 */
final class RegistryProbe {

    private RegistryProbe() {
    }

    /**
     * @return whether a registry already exists for {@code key} (vanilla root or
     * Forge-wrapped). If {@code false}, the provider should create one.
     */
    static boolean exists(ResourceKey<? extends Registry<?>> key) {
        // Vanilla built-in registries are keyed under the ROOT registry.
        if (BuiltInRegistries.REGISTRY.containsKey(key.location())) {
            return true;
        }
        // Forge-managed registries.
        IForgeRegistry<?> forge = forgeRegistry(key);
        return forge != null;
    }

    /**
     * Resolves the live vanilla {@link Registry} for a key. Used by custom registries
     * that were registered through vanilla means, and as a fallback.
     */
    @SuppressWarnings("unchecked")
    static <T> Registry<T> lookup(ResourceKey<? extends Registry<T>> key) {
        Registry<?> root = BuiltInRegistries.REGISTRY;
        Registry<?> registry = (Registry<?>) ((Registry<Object>) (Registry<?>) root).get(key.location());
        if (registry != null) {
            return (Registry<T>) registry;
        }
        throw new IllegalStateException("No vanilla registry found for key " + key.location()
                + " — if this is a custom registry it must be created via DeferredRegister.makeRegistry().");
    }

    @SuppressWarnings("unchecked")
    private static IForgeRegistry<?> forgeRegistry(ResourceKey<? extends Registry<?>> key) {
        try {
            return RegistryManager.ACTIVE.getRegistry((ResourceKey) key);
        } catch (Throwable t) {
            return null;
        }
    }
}

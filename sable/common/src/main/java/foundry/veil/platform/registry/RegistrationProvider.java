package foundry.veil.platform.registry;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.ServiceLoader;
import java.util.function.Supplier;

/**
 * Backport shim for {@code foundry.veil.platform.registry.RegistrationProvider}.
 *
 * <p>Mirrors the upstream Veil 1.21 contract. The concrete implementation is
 * platform specific and provided via a {@link Factory} resolved through
 * {@link ServiceLoader} (Architectury-style), matching how the rest of Sable
 * loads platform services ({@code dev.ryanhcode.sable.platform.SablePlatformUtil}).</p>
 *
 * <p>On Forge 1.20.1 the backing implementation lives in the {@code forge}
 * module and wraps {@link net.minecraftforge.registries.DeferredRegister}. The
 * {@code common} module must NOT reference Forge types directly, hence the
 * service indirection.</p>
 *
 * <p>Observed call-site surface (Sable + Aeronautics, ~26 uses):</p>
 * <ul>
 *     <li>{@code RegistrationProvider.get(ResourceKey<Registry<T>>, modId)} — custom registries
 *         (e.g. {@code ForceGroups}, {@code PhysicsBlockPropertyTypes}) and vanilla keys
 *         (e.g. {@code Registries.ARMOR_MATERIAL}, {@code Registries.DATA_COMPONENT_TYPE}).</li>
 *     <li>{@code RegistrationProvider.get(Registry<T>, modId)} — vanilla registry instances
 *         (e.g. {@code BuiltInRegistries.SOUND_EVENT}).</li>
 *     <li>{@code .register(String, Supplier<T>)} and {@code .register(ResourceLocation, Supplier<T>)}.</li>
 *     <li>{@code .asVanillaRegistry()} — read back as a vanilla {@link Registry} for
 *         {@code .size()}, {@code .containsKey()}, {@code .get()}.</li>
 * </ul>
 *
 * @param <T> the registry value type
 */
public abstract class RegistrationProvider<T> {

    private static Factory factory;

    /**
     * Obtain a provider for a registry identified by its resource key. Works for
     * both vanilla registry keys and custom (Veil/Sable-created) registries.
     *
     * @param resourceKey the registry key
     * @param modId       the owning mod id
     * @param <T>         the registry value type
     * @return a provider bound to that registry
     */
    public static <T> RegistrationProvider<T> get(ResourceKey<? extends Registry<T>> resourceKey, String modId) {
        return factory().create(resourceKey, modId);
    }

    /**
     * Obtain a provider for an existing vanilla registry instance.
     *
     * @param registry the vanilla registry
     * @param modId    the owning mod id
     * @param <T>      the registry value type
     * @return a provider bound to that registry
     */
    public static <T> RegistrationProvider<T> get(Registry<T> registry, String modId) {
        return factory().create(registry, modId);
    }

    private static Factory factory() {
        Factory f = factory;
        if (f == null) {
            f = ServiceLoader.load(Factory.class, RegistrationProvider.class.getClassLoader())
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "No RegistrationProvider.Factory service found. " +
                                    "The platform (forge) module must register a foundry.veil.platform.registry.RegistrationProvider$Factory service."));
            factory = f;
        }
        return f;
    }

    /**
     * Register an object by simple name (namespaced with the provider's mod id).
     *
     * @param name     the path of the object's id
     * @param supplier the object factory
     * @param <I>      the concrete value type
     * @return a lazy reference to the registered object
     */
    public abstract <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> supplier);

    /**
     * Register an object by its full {@link ResourceLocation}.
     *
     * @param id       the id of the object
     * @param supplier the object factory
     * @param <I>      the concrete value type
     * @return a lazy reference to the registered object
     */
    public abstract <I extends T> RegistryObject<I> register(ResourceLocation id, Supplier<? extends I> supplier);

    /**
     * @return all entries registered through this provider
     */
    public abstract Collection<RegistryObject<T>> getEntries();

    /**
     * @return the underlying vanilla registry. For custom registries this is the
     * registry created/forwarded by the platform.
     */
    public abstract Registry<T> asVanillaRegistry();

    /**
     * @return the owning mod id
     */
    public abstract String getModId();

    /**
     * Platform factory, resolved via {@link ServiceLoader}. Implemented in the
     * {@code forge} module.
     */
    public interface Factory {

        <T> RegistrationProvider<T> create(ResourceKey<? extends Registry<T>> resourceKey, String modId);

        <T> RegistrationProvider<T> create(Registry<T> registry, String modId);
    }
}

package foundry.veil.forge.platform.registry;

import com.mojang.serialization.Lifecycle;
import foundry.veil.platform.registry.RegistrationProvider;
import foundry.veil.platform.registry.RegistryObject;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLModContainer;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * Forge 1.20.1 implementation of {@link RegistrationProvider}.
 *
 * <p>Two cases observed in Sable/Aeronautics:</p>
 * <ul>
 *     <li><b>Vanilla / existing registries</b> (e.g. {@code ARMOR_MATERIAL},
 *         {@code SOUND_EVENT}) — deferred to Forge via {@link DeferredRegister}.</li>
 *     <li><b>Custom registries</b> (e.g. {@code force_groups},
 *         {@code physics_block_properties}) — backed by a <b>synchronous</b>
 *         {@link MappedRegistry}. Sable registers entries during static init (mod
 *         construction) and immediately reads {@code size()/get()/containsKey()};
 *         Forge's {@code DeferredRegister.makeRegistry} only populates at
 *         {@code RegisterEvent}, which is too late, so we keep our own registry.</li>
 * </ul>
 */
public final class ForgeRegistrationProvider<T> extends RegistrationProvider<T> {

    private final String modId;
    private final ResourceKey<? extends Registry<T>> registryKey;
    private final List<RegistryObject<T>> entries = new ArrayList<>();

    /** Vanilla/existing-registry path (null for custom). */
    private final DeferredRegister<T> register;
    /** Custom-registry path: synchronous, available immediately (null for vanilla). */
    private final MappedRegistry<T> customRegistry;

    private ForgeRegistrationProvider(String modId,
                                      ResourceKey<? extends Registry<T>> registryKey,
                                      DeferredRegister<T> register,
                                      MappedRegistry<T> customRegistry) {
        this.modId = modId;
        this.registryKey = registryKey;
        this.register = register;
        this.customRegistry = customRegistry;
        if (register != null) {
            register.register(modBus());
        }
    }

    static <T> ForgeRegistrationProvider<T> ofKey(ResourceKey<? extends Registry<T>> key, String modId) {
        if (RegistryProbe.exists(key)) {
            // Vanilla/Forge registry already exists — defer to it.
            return new ForgeRegistrationProvider<>(modId, key, DeferredRegister.create(key, modId), null);
        }
        // Brand-new custom registry — synchronous MappedRegistry so entries are usable at clinit.
        MappedRegistry<T> reg = new MappedRegistry<>(key, Lifecycle.stable());
        return new ForgeRegistrationProvider<>(modId, key, null, reg);
    }

    @SuppressWarnings("unchecked")
    static <T> ForgeRegistrationProvider<T> ofRegistry(Registry<T> registry, String modId) {
        ResourceKey<? extends Registry<T>> key = registry.key();
        return new ForgeRegistrationProvider<>(modId, key,
                DeferredRegister.create((ResourceKey<Registry<T>>) key, modId), null);
    }

    private static IEventBus modBus() {
        ModContainer container = ModLoadingContext.get().getActiveContainer();
        if (container instanceof FMLModContainer fml) {
            return fml.getEventBus();
        }
        return FMLJavaModLoadingContext.get().getModEventBus();
    }

    @Override
    public <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> supplier) {
        return this.register(new ResourceLocation(this.modId, name), supplier);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <I extends T> RegistryObject<I> register(ResourceLocation id, Supplier<? extends I> supplier) {
        if (this.customRegistry != null) {
            // Synchronous: realise the value and register it into our own registry right now.
            final I value = supplier.get();
            Registry.register((Registry) this.customRegistry, id, value);
            final RegistryObject<I> wrapped =
                    new ImmediateRegistryObject<>(id, value, (Registry<I>) (Registry) this.customRegistry);
            this.entries.add((RegistryObject) wrapped);
            return wrapped;
        }
        final net.minecraftforge.registries.RegistryObject<I> forgeObject =
                (net.minecraftforge.registries.RegistryObject<I>) this.register.register(id.getPath(), supplier);
        final ForgeRegistryObject<I> wrapped = new ForgeRegistryObject<>(forgeObject);
        this.entries.add((RegistryObject) wrapped);
        return wrapped;
    }

    @Override
    public Collection<RegistryObject<T>> getEntries() {
        return this.entries;
    }

    @Override
    public Registry<T> asVanillaRegistry() {
        if (this.customRegistry != null) {
            return this.customRegistry;
        }
        return RegistryProbe.lookup(this.registryKey);
    }

    @Override
    public String getModId() {
        return this.modId;
    }

    /** Immediate {@link RegistryObject} for the synchronous custom-registry path. */
    static final class ImmediateRegistryObject<T> implements RegistryObject<T> {
        private final ResourceLocation id;
        private final T value;
        private final Registry<T> registry;

        ImmediateRegistryObject(ResourceLocation id, T value, Registry<T> registry) {
            this.id = id;
            this.value = value;
            this.registry = registry;
        }

        @Override
        public ResourceKey<T> getResourceKey() {
            return ResourceKey.create(this.registry.key(), this.id);
        }

        @Override
        public ResourceLocation getId() {
            return this.id;
        }

        @Override
        public boolean isPresent() {
            return true;
        }

        @Override
        public T get() {
            return this.value;
        }

        @Override
        public Holder<T> asHolder() {
            return this.registry.wrapAsHolder(this.value);
        }
    }

    /** Wraps a Forge {@link net.minecraftforge.registries.RegistryObject} for the vanilla path. */
    static final class ForgeRegistryObject<T> implements RegistryObject<T> {
        private final net.minecraftforge.registries.RegistryObject<T> delegate;

        ForgeRegistryObject(net.minecraftforge.registries.RegistryObject<T> delegate) {
            this.delegate = delegate;
        }

        @Override
        @SuppressWarnings("unchecked")
        public ResourceKey<T> getResourceKey() {
            return (ResourceKey<T>) this.delegate.getKey();
        }

        @Override
        public ResourceLocation getId() {
            return this.delegate.getId();
        }

        @Override
        public boolean isPresent() {
            return this.delegate.isPresent();
        }

        @Override
        public T get() {
            return this.delegate.get();
        }

        @Override
        public Holder<T> asHolder() {
            return this.delegate.getHolder().orElseThrow(() ->
                    new IllegalStateException("No holder for " + this.delegate.getId()));
        }
    }
}

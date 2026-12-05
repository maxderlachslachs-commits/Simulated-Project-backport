package dev.eriksonn.aeronautics.registry;

import dev.simulated_team.simulated.registrate.SimulatedRegistrate;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import dev.eriksonn.aeronautics.content.blocks.hot_air.lifting_gas.LiftingGasType;
import dev.eriksonn.aeronautics.index.AeroRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

public class AeroRegistrate extends SimulatedRegistrate {
    public AeroRegistrate(final ResourceLocation initialSection, final String modId) {
        super(initialSection, modId);
    }

    // 1.20.1: the custom lifting-gas registry is the Veil-shim's SYNCHRONOUS MappedRegistry,
    // deliberately unknown to Forge's RegistryManager. Routing it through Registrate#simple created
    // Forge RegistryObjects whose object-holder resolution then failed at postRegisterEvents.
    // Register directly + immediately instead (same rationale as SimulatedRegistrate#navTarget);
    // callers only need Supplier semantics.
    public <T extends LiftingGasType> Supplier<T> liftingGasType(final String name, final NonNullSupplier<T> type) {
        final ResourceLocation id = new ResourceLocation(this.getModid(), name);
        final T value = type.get();
        Registry.register(AeroRegistries.LIFTING_GAS_TYPE.asVanillaRegistry(), id, value);
        return () -> value;
    }
}

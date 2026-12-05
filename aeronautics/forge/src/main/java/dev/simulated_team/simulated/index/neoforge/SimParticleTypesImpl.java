package dev.simulated_team.simulated.index.neoforge;

import com.simibubi.create.foundation.utility.CreateLang;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.index.SimParticleTypes;
import net.minecraft.core.particles.ParticleType;
// 1.20.1: forge bus/event/registry types.
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class SimParticleTypesImpl {

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, Simulated.MOD_ID);

    public static void register(final IEventBus modEventBus) {
        for (final SimParticleTypes type : SimParticleTypes.values()) {
            final String name = CreateLang.asId(type.name());
            PARTICLE_TYPES.register(name, () -> {
                return type.get();
            });
        }

        PARTICLE_TYPES.register(modEventBus);
    }

    // 1.20.1: FIX - split out of register(), which used to call this unconditionally from the
    // common @Mod constructor. addListener(...) on a client-only event class forces the JVM to
    // resolve RegisterParticleProvidersEvent (and its ParticleEngine dependency) the instant this
    // line runs, not when the event fires - so every dedicated server crashed at mod construction.
    // Call only from SimulatedNeoForgeClient.init(), behind the DistExecutor client gate.
    public static void registerClientEventListeners(final IEventBus modEventBus) {
        modEventBus.addListener(SimParticleTypesImpl::registerParticleProviders);
    }

    public static void registerParticleProviders(final RegisterParticleProvidersEvent event) {
        SimParticleTypes.registerClientParticles((x) -> {
            x.getTypeFactory().get().register((ParticleType) x.getObject(), event);
        });
    }
}

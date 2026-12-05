package dev.eriksonn.aeronautics.neoforge.index;

import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.index.AeroParticleTypes;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.core.particles.ParticleType;
// 1.20.1: DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE, ...) -> ForgeRegistries.PARTICLE_TYPES;
// event/registry classes move to their net.minecraftforge packages.
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class AeroParticleTypesNeoForge {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, Aeronautics.MOD_ID);

    public static void registerEventListeners(final IEventBus modEventBus) {
        for (final AeroParticleTypes type : AeroParticleTypes.values()) {
            final String name = CreateLang.asId(type.name());
            PARTICLE_TYPES.register(name, type::get);
        }

        PARTICLE_TYPES.register(modEventBus);
    }

    // 1.20.1: FIX - split out of registerEventListeners(), which used to call this unconditionally
    // from the common @Mod constructor. addListener(...) on a client-only event class does not wait
    // for the event to fire: Forge/LambdaMetafactory has to resolve RegisterParticleProvidersEvent
    // (which pulls in ParticleEngine) the instant this line runs, so every dedicated server crashed
    // at mod construction with "Attempted to load class .../ParticleEngine for invalid dist
    // DEDICATED_SERVER". Call only from AeronauticsNeoForgeClient.init(), behind the DistExecutor
    // client gate.
    public static void registerClientEventListeners(final IEventBus modEventBus) {
        modEventBus.addListener(AeroParticleTypesNeoForge::registerParticleProviders);
    }

    public static void registerParticleProviders(final RegisterParticleProvidersEvent event) {
        AeroParticleTypes.registerClientParticles((x) -> {
            //noinspection rawtypes,unchecked
            x.getTypeFactory().get().register((ParticleType) x.getObject(), event);
        });
    }

}

package dev.simulated_team.simulated.neoforge.service;

import dev.simulated_team.simulated.service.SimEntityDataSerialization;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

// 1.20.1: NeoForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS -> ForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS
// (Forge 1.20.1 has the same custom registry for EntityDataSerializer).
public class NeoForgeSimEntityDataSerialization implements SimEntityDataSerialization {

    private static final DeferredRegister<EntityDataSerializer<?>> REGISTER = DeferredRegister.create(ForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS, "simulated");

    public static void register(final IEventBus modEventBus) {
        REGISTER.register(modEventBus);
    }

    @Override
    public <A, T extends EntityDataSerializer<A>> void registerDataSerializer(final String name, final T serializer) {
        REGISTER.register(name, () -> serializer);
    }
}

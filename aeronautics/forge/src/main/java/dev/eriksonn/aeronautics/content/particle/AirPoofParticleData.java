package dev.eriksonn.aeronautics.content.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.serialization.Codec;
import com.simibubi.create.foundation.particle.ICustomParticleDataWithSprite;
import dev.eriksonn.aeronautics.index.AeroParticleTypes;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;

// 1.20.1: ParticleOptions requires writeToNetwork/writeToString and Create's ICustomParticleData
// expects a Codec + ParticleOptions.Deserializer instead of the 1.20.5+ MapCodec/StreamCodec pair.
public class AirPoofParticleData implements ParticleOptions, ICustomParticleDataWithSprite<AirPoofParticleData> {

    // 1.3.1 (61fe1d0): the particle carries no data, so a single shared instance is used everywhere and
    // the codec is a unit of it - a fresh object per spawn was the bug being fixed upstream.
    public static final AirPoofParticleData INSTANCE = new AirPoofParticleData();

    private static final Codec<AirPoofParticleData> CODEC = Codec.unit(INSTANCE);

    @SuppressWarnings("deprecation")
    public static final ParticleOptions.Deserializer<AirPoofParticleData> DESERIALIZER = new ParticleOptions.Deserializer<>() {
        @Override
        public AirPoofParticleData fromCommand(final ParticleType<AirPoofParticleData> type, final StringReader reader) {
            return INSTANCE;
        }

        @Override
        public AirPoofParticleData fromNetwork(final ParticleType<AirPoofParticleData> type, final FriendlyByteBuf buffer) {
            return INSTANCE;
        }
    };

    @Override
    public ParticleEngine.SpriteParticleRegistration<AirPoofParticleData> getMetaFactory() {
        return AirPoofParticle.Factory::new;
    }

    @Override
    public Codec<AirPoofParticleData> getCodec(final ParticleType<AirPoofParticleData> type) {
        return CODEC;
    }

    @SuppressWarnings("deprecation")
    @Override
    public ParticleOptions.Deserializer<AirPoofParticleData> getDeserializer() {
        return DESERIALIZER;
    }

    @Override
    public ParticleType<?> getType() {
        return AeroParticleTypes.AIR_POOF.get();
    }

    @Override
    public void writeToNetwork(final FriendlyByteBuf buffer) {
        // no data
    }

    @Override
    public String writeToString() {
        return BuiltInRegistries.PARTICLE_TYPE.getKey(this.getType()).toString();
    }
}

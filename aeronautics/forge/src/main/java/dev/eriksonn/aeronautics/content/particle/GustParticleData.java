package dev.eriksonn.aeronautics.content.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.foundation.particle.ICustomParticleDataWithSprite;
import dev.eriksonn.aeronautics.index.AeroParticleTypes;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.ExtraCodecs;
import org.joml.Quaternionf;

// 1.20.1: ParticleOptions requires writeToNetwork/writeToString and Create's ICustomParticleData
// expects a Codec + ParticleOptions.Deserializer instead of the 1.20.5+ MapCodec/StreamCodec pair.
public record GustParticleData(
        Quaternionf orientation) implements ParticleOptions, ICustomParticleDataWithSprite<GustParticleData> {

    private static final Codec<GustParticleData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.QUATERNIONF.fieldOf("orientation").forGetter(o -> o.orientation)
    ).apply(instance, GustParticleData::new));

    @SuppressWarnings("deprecation")
    public static final ParticleOptions.Deserializer<GustParticleData> DESERIALIZER = new ParticleOptions.Deserializer<>() {
        @Override
        public GustParticleData fromCommand(final ParticleType<GustParticleData> type, final StringReader reader) {
            // command-spawned gusts use the identity orientation
            return new GustParticleData();
        }

        @Override
        public GustParticleData fromNetwork(final ParticleType<GustParticleData> type, final FriendlyByteBuf buffer) {
            return new GustParticleData(new Quaternionf(buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat()));
        }
    };

    public GustParticleData() {
        this(new Quaternionf());
    }

    @Override
    public ParticleEngine.SpriteParticleRegistration<GustParticleData> getMetaFactory() {
        return GustParticle.Factory::new;
    }

    @Override
    public Codec<GustParticleData> getCodec(final ParticleType<GustParticleData> type) {
        return CODEC;
    }

    @SuppressWarnings("deprecation")
    @Override
    public ParticleOptions.Deserializer<GustParticleData> getDeserializer() {
        return DESERIALIZER;
    }

    @Override
    public ParticleType<?> getType() {
        return AeroParticleTypes.GUST.get();
    }

    @Override
    public void writeToNetwork(final FriendlyByteBuf buffer) {
        buffer.writeFloat(this.orientation.x());
        buffer.writeFloat(this.orientation.y());
        buffer.writeFloat(this.orientation.z());
        buffer.writeFloat(this.orientation.w());
    }

    @Override
    public String writeToString() {
        return BuiltInRegistries.PARTICLE_TYPE.getKey(this.getType()).toString();
    }
}

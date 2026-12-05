package dev.eriksonn.aeronautics.content.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.foundation.particle.ICustomParticleDataWithSprite;
import dev.eriksonn.aeronautics.index.AeroParticleTypes;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;

// 1.20.1: ParticleOptions requires writeToNetwork/writeToString and Create's ICustomParticleData
// expects a Codec + ParticleOptions.Deserializer instead of the 1.20.5+ MapCodec/StreamCodec pair.
public class LevititeSparkleParticleData implements ParticleOptions, ICustomParticleDataWithSprite<LevititeSparkleParticleData> {
    public static final int LEVITITE_GREEN = 9424022;
    public static final int LEVITITE_PINK = 15521489;

    public static final Codec<LevititeSparkleParticleData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.INT.fieldOf("color").forGetter(p -> p.color)
            ).apply(instance, LevititeSparkleParticleData::new));

    @SuppressWarnings("deprecation")
    public static final ParticleOptions.Deserializer<LevititeSparkleParticleData> DESERIALIZER = new ParticleOptions.Deserializer<>() {
        @Override
        public LevititeSparkleParticleData fromCommand(final ParticleType<LevititeSparkleParticleData> type, final StringReader reader) throws CommandSyntaxException {
            reader.expect(' ');
            return new LevititeSparkleParticleData(reader.readInt());
        }

        @Override
        public LevititeSparkleParticleData fromNetwork(final ParticleType<LevititeSparkleParticleData> type, final FriendlyByteBuf buffer) {
            return new LevititeSparkleParticleData(buffer.readInt());
        }
    };

    public final int color;

    public LevititeSparkleParticleData(final int color) {
        this.color = color;
    }

    public LevititeSparkleParticleData() {
        this(LEVITITE_GREEN);
    }

    @Override
    public ParticleEngine.SpriteParticleRegistration<LevititeSparkleParticleData> getMetaFactory() {
        return LevititeSparkleParticle.Factory::new;
    }

    @Override
    public Codec<LevititeSparkleParticleData> getCodec(final ParticleType<LevititeSparkleParticleData> type) {
        return CODEC;
    }

    @SuppressWarnings("deprecation")
    @Override
    public ParticleOptions.Deserializer<LevititeSparkleParticleData> getDeserializer() {
        return DESERIALIZER;
    }

    @Override
    public ParticleType<?> getType() {
        return AeroParticleTypes.LEVITITE_SPARKLE.get();
    }

    @Override
    public void writeToNetwork(final FriendlyByteBuf buffer) {
        buffer.writeInt(this.color);
    }

    @Override
    public String writeToString() {
        return BuiltInRegistries.PARTICLE_TYPE.getKey(this.getType()) + " " + this.color;
    }
}

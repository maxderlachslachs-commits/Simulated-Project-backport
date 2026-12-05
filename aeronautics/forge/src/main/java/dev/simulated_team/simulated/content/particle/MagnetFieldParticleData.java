package dev.simulated_team.simulated.content.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.foundation.particle.ICustomParticleDataWithSprite;
import dev.simulated_team.simulated.index.SimParticleTypes;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;

import java.util.Locale;

public class MagnetFieldParticleData implements ParticleOptions, ICustomParticleDataWithSprite<MagnetFieldParticleData> {
    // 1.20.1: Codec instead of MapCodec (Create's ICustomParticleData contract)
    public static final Codec<MagnetFieldParticleData> CODEC = RecordCodecBuilder.create((i) -> {
        return i.group(Codec.BOOL.fieldOf("negative").forGetter((p) -> {
            return p.negative;
        })).apply(i, MagnetFieldParticleData::new);
    });

    // 1.20.1: old ParticleOptions.Deserializer API replaces StreamCodec
    public static final ParticleOptions.Deserializer<MagnetFieldParticleData> DESERIALIZER = new ParticleOptions.Deserializer<>() {
        @Override
        public MagnetFieldParticleData fromCommand(final ParticleType<MagnetFieldParticleData> type, final StringReader reader) throws CommandSyntaxException {
            reader.expect(' ');
            return new MagnetFieldParticleData(reader.readBoolean());
        }

        @Override
        public MagnetFieldParticleData fromNetwork(final ParticleType<MagnetFieldParticleData> type, final FriendlyByteBuf buf) {
            return new MagnetFieldParticleData(buf.readBoolean());
        }
    };

    private boolean negative;

    public MagnetFieldParticleData(final boolean negative) {
        this.negative = negative;
    }

    public MagnetFieldParticleData() {
        this.negative = false;
    }

    public ParticleType<?> getType() {
        return SimParticleTypes.MAGNET_FIELD.get();
    }

    public Codec<MagnetFieldParticleData> getCodec(final ParticleType<MagnetFieldParticleData> type) {
        return CODEC;
    }

    public ParticleEngine.SpriteParticleRegistration<MagnetFieldParticleData> getMetaFactory() {
        return MagnetFieldParticle.Factory::new;
    }

    @Override
    public ParticleOptions.Deserializer<MagnetFieldParticleData> getDeserializer() {
        return DESERIALIZER;
    }

    // 1.20.1: ParticleOptions network/string serialization
    @Override
    public void writeToNetwork(final FriendlyByteBuf buf) {
        buf.writeBoolean(this.negative);
    }

    @Override
    public String writeToString() {
        return String.format(Locale.ROOT, "%s %b",
                BuiltInRegistries.PARTICLE_TYPE.getKey(this.getType()), this.negative);
    }

    public boolean isNegative() {
        return this.negative;
    }

    public void setNegative(final boolean negative) {
        this.negative = negative;
    }
}

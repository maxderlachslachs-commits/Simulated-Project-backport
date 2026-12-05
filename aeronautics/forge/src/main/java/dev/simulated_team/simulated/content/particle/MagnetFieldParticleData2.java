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
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

public class MagnetFieldParticleData2 implements ParticleOptions, ICustomParticleDataWithSprite<MagnetFieldParticleData2> {
    // 1.20.1: Codec instead of MapCodec (Create's ICustomParticleData contract)
    public static final Codec<MagnetFieldParticleData2> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Vec3.CODEC.fieldOf("previous_offset").forGetter(p -> p.previousOffset),
            Vec3.CODEC.fieldOf("next_offset").forGetter(p -> p.nextOffset),
            Codec.BOOL.fieldOf("negative").forGetter(p -> p.negative),
            Codec.INT.fieldOf("timeUntilEnd").forGetter(p -> p.timeUntilEnd)
    ).apply(instance, MagnetFieldParticleData2::new));

    // 1.20.1: old ParticleOptions.Deserializer API replaces StreamCodec
    public static final ParticleOptions.Deserializer<MagnetFieldParticleData2> DESERIALIZER = new ParticleOptions.Deserializer<>() {
        @Override
        public MagnetFieldParticleData2 fromCommand(final ParticleType<MagnetFieldParticleData2> type, final StringReader reader) throws CommandSyntaxException {
            reader.expect(' ');
            final double px = reader.readDouble();
            reader.expect(' ');
            final double py = reader.readDouble();
            reader.expect(' ');
            final double pz = reader.readDouble();
            reader.expect(' ');
            final double nx = reader.readDouble();
            reader.expect(' ');
            final double ny = reader.readDouble();
            reader.expect(' ');
            final double nz = reader.readDouble();
            reader.expect(' ');
            final boolean negative = reader.readBoolean();
            reader.expect(' ');
            final int timeUntilEnd = reader.readInt();
            return new MagnetFieldParticleData2(new Vec3(px, py, pz), new Vec3(nx, ny, nz), negative, timeUntilEnd);
        }

        @Override
        public MagnetFieldParticleData2 fromNetwork(final ParticleType<MagnetFieldParticleData2> type, final FriendlyByteBuf buf) {
            return new MagnetFieldParticleData2(
                    new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                    new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                    buf.readBoolean(), buf.readVarInt());
        }
    };

    Vec3 previousOffset;
    Vec3 nextOffset;
    private boolean negative;
    private int timeUntilEnd;

    public MagnetFieldParticleData2(final Vec3 previousOffset, final Vec3 nextOffset, final boolean negative, final int timeUntilEnd) {
        this.negative = negative;
        this.previousOffset = previousOffset;
        this.nextOffset = nextOffset;
        this.timeUntilEnd = timeUntilEnd;
    }

    public MagnetFieldParticleData2() {
        this.negative = false;
    }

    public ParticleType<?> getType() {
        return SimParticleTypes.MAGNET_FIELD2.get();
    }

    public Codec<MagnetFieldParticleData2> getCodec(final ParticleType<MagnetFieldParticleData2> type) {
        return CODEC;
    }

    public ParticleEngine.SpriteParticleRegistration<MagnetFieldParticleData2> getMetaFactory() {
        return MagnetFieldParticle2.Factory::new;
    }

    @Override
    public ParticleOptions.Deserializer<MagnetFieldParticleData2> getDeserializer() {
        return DESERIALIZER;
    }

    // 1.20.1: ParticleOptions network/string serialization
    @Override
    public void writeToNetwork(final FriendlyByteBuf buf) {
        buf.writeDouble(this.previousOffset.x);
        buf.writeDouble(this.previousOffset.y);
        buf.writeDouble(this.previousOffset.z);
        buf.writeDouble(this.nextOffset.x);
        buf.writeDouble(this.nextOffset.y);
        buf.writeDouble(this.nextOffset.z);
        buf.writeBoolean(this.negative);
        buf.writeVarInt(this.timeUntilEnd);
    }

    @Override
    public String writeToString() {
        return String.format(Locale.ROOT, "%s %.2f %.2f %.2f %.2f %.2f %.2f %b %d",
                BuiltInRegistries.PARTICLE_TYPE.getKey(this.getType()),
                this.previousOffset.x, this.previousOffset.y, this.previousOffset.z,
                this.nextOffset.x, this.nextOffset.y, this.nextOffset.z,
                this.negative, this.timeUntilEnd);
    }

    public boolean isNegative() {
        return this.negative;
    }

    public int getTimeUntilEnd()
    {
        return this.timeUntilEnd;
    }

    public void setNegative(final boolean negative) {
        this.negative = negative;
    }
}

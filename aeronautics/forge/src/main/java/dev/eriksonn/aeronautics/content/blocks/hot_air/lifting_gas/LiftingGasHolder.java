package dev.eriksonn.aeronautics.content.blocks.hot_air.lifting_gas;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eriksonn.aeronautics.index.AeroRegistries;

public record LiftingGasHolder(LiftingGasType type, LiftingGasData data) {
    // 1.20.1: lifting gases register directly into the Veil-shim registry (not through Registrate),
    // so registrate's byNameCodecExpanded no longer sees them; resolve through the registry itself.
    public static Codec<LiftingGasHolder> CODEC = RecordCodecBuilder.create((instance) ->
            instance.group(AeroRegistries.LIFTING_GAS_TYPE.asVanillaRegistry().byNameCodec().fieldOf("type").forGetter(LiftingGasHolder::type),
                            LiftingGasData.CODEC.fieldOf("data").forGetter(LiftingGasHolder::data))
                    .apply(instance, LiftingGasHolder::new));

    @Override
    public boolean equals(final Object o) {
        if (!(o instanceof LiftingGasHolder))
            return false;

        return this.type == ((LiftingGasHolder) o).type;
    }
}

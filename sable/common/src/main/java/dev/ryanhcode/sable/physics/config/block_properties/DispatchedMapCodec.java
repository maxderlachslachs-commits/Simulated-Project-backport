package dev.ryanhcode.sable.physics.config.block_properties;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

/**
 * 1.20.1 backport of {@code Codec.dispatchedMap} (added to DataFixerUpper in MC 1.20.5+).
 * <p>
 * Encodes/decodes a {@link Map} whose values are serialized with a value codec chosen per-key by
 * {@code valueCodecFunction}. Mirrors the vanilla {@code DispatchedMapCodec} semantics.
 *
 * @param keyCodec           codec for the map keys
 * @param valueCodecFunction maps a decoded key to the codec used for its value
 */
public record DispatchedMapCodec<K, V>(Codec<K> keyCodec,
                                       Function<K, Codec<? extends V>> valueCodecFunction) implements Codec<Map<K, V>> {

    public static <K, V> Codec<Map<K, V>> dispatchedMap(final Codec<K> keyCodec,
                                                        final Function<K, Codec<? extends V>> valueCodecFunction) {
        return new DispatchedMapCodec<>(keyCodec, valueCodecFunction);
    }

    @Override
    public <T> DataResult<Pair<Map<K, V>, T>> decode(final DynamicOps<T> ops, final T input) {
        return ops.getMap(input).flatMap(mapLike -> {
            final Map<K, V> result = new HashMap<>();
            final AtomicReference<DataResult<Map<K, V>>> dataResult = new AtomicReference<>(DataResult.success(result));

            mapLike.entries().forEach(entry -> {
                final DataResult<K> keyResult = this.keyCodec.parse(ops, entry.getFirst());
                final DataResult<V> valueResult = keyResult.flatMap(key -> {
                    @SuppressWarnings("unchecked") final Codec<V> valueCodec = (Codec<V>) this.valueCodecFunction.apply(key);
                    return valueCodec.parse(ops, entry.getSecond());
                });

                final DataResult<Pair<K, V>> entryResult = keyResult.apply2(Pair::of, valueResult);

                dataResult.set(dataResult.get().apply2((map, pair) -> {
                    map.put(pair.getFirst(), pair.getSecond());
                    return map;
                }, entryResult));
            });

            return dataResult.get().map(map -> Pair.of(map, input));
        });
    }

    @Override
    public <T> DataResult<T> encode(final Map<K, V> input, final DynamicOps<T> ops, final T prefix) {
        final var mapBuilder = ops.mapBuilder();

        for (final Map.Entry<K, V> entry : input.entrySet()) {
            final K key = entry.getKey();
            @SuppressWarnings("unchecked") final Codec<V> valueCodec = (Codec<V>) this.valueCodecFunction.apply(key);
            mapBuilder.add(this.keyCodec.encodeStart(ops, key), valueCodec.encodeStart(ops, entry.getValue()));
        }

        return mapBuilder.build(prefix);
    }
}

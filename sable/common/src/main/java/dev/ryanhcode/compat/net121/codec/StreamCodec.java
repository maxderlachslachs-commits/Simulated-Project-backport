package dev.ryanhcode.compat.net121.codec;

import com.mojang.datafixers.util.Function3;
import com.mojang.datafixers.util.Function4;
import com.mojang.datafixers.util.Function5;
import com.mojang.datafixers.util.Function6;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * 1.21 {@code net.minecraft.network.codec.StreamCodec} shim for 1.20.1 (Forge / Mojmap).
 *
 * <p>A {@code StreamCodec<B, V>} encodes/decodes a value {@code V} against a buffer {@code B}. It is
 * both a {@link StreamEncoder} and a {@link StreamDecoder}. The static {@code composite} factories,
 * {@link #of}, {@link #unit}, the instance {@link #map}, and {@link #apply} mirror the vanilla 1.21
 * API exactly so that mod code compiles after only an import rewrite.</p>
 *
 * <p><b>Variance.</b> Every {@code composite} component codec is typed {@code StreamCodec<? super B, T>}.
 * This is mandatory: call-sites freely mix {@code ByteBufCodecs} constants (which are
 * {@code StreamCodec<ByteBuf, ...>}) into a composite whose buffer is
 * {@code RegistryFriendlyByteBuf} / {@code FriendlyByteBuf}. A {@code StreamCodec<ByteBuf, T>} is a
 * valid {@code StreamCodec<? super RegistryFriendlyByteBuf, T>} because {@code ByteBuf} is a
 * supertype of the buffer.</p>
 */
public interface StreamCodec<B, V> extends StreamEncoder<B, V>, StreamDecoder<B, V> {

    // ------------------------------------------------------------------
    // Factories
    // ------------------------------------------------------------------

    static <B, V> StreamCodec<B, V> of(final StreamEncoder<? super B, ? super V> encoder,
                                       final StreamDecoder<? super B, ? extends V> decoder) {
        return new StreamCodec<>() {
            @Override
            public V decode(final B buffer) {
                return decoder.decode(buffer);
            }

            @Override
            public void encode(final B buffer, final V value) {
                encoder.encode(buffer, value);
            }
        };
    }

    /**
     * Variant where the encoder is a member encoder ({@code value.encode(buffer)} style). Mirrors
     * vanilla {@code StreamCodec.ofMember}.
     */
    static <B, V> StreamCodec<B, V> ofMember(final StreamMemberEncoder<? super B, V> encoder,
                                             final StreamDecoder<? super B, ? extends V> decoder) {
        return new StreamCodec<>() {
            @Override
            public V decode(final B buffer) {
                return decoder.decode(buffer);
            }

            @Override
            public void encode(final B buffer, final V value) {
                encoder.encode(value, buffer);
            }
        };
    }

    /**
     * A codec that always decodes a constant value and writes nothing.
     */
    static <B, V> StreamCodec<B, V> unit(final V value) {
        return new StreamCodec<>() {
            @Override
            public V decode(final B buffer) {
                return value;
            }

            @Override
            public void encode(final B buffer, final V ignored) {
                // unit codecs write nothing
            }
        };
    }

    // ------------------------------------------------------------------
    // Instance transforms
    // ------------------------------------------------------------------

    default <S> StreamCodec<B, S> map(final Function<? super V, ? extends S> to,
                                      final Function<? super S, ? extends V> from) {
        final StreamCodec<B, V> self = this;
        return new StreamCodec<>() {
            @Override
            public S decode(final B buffer) {
                return to.apply(self.decode(buffer));
            }

            @Override
            public void encode(final B buffer, final S value) {
                self.encode(buffer, from.apply(value));
            }
        };
    }

    /**
     * Applies a {@link CodecOperation} to this codec. Enables {@code element.apply(ByteBufCodecs.list())}.
     */
    default <S> StreamCodec<B, S> apply(final CodecOperation<B, V, S> operation) {
        return operation.apply(this);
    }

    /**
     * Adapts this codec to a buffer subtype {@code O} that still satisfies {@code B}. Mirrors vanilla
     * {@code StreamCodec.mapStream} (rarely used directly, provided for completeness).
     */
    default <O extends B> StreamCodec<O, V> mapStream(final Function<O, ? extends B> bufferMapper) {
        final StreamCodec<B, V> self = this;
        return new StreamCodec<>() {
            @Override
            public V decode(final O buffer) {
                return self.decode(buffer);
            }

            @Override
            public void encode(final O buffer, final V value) {
                self.encode(buffer, value);
            }
        };
    }

    // ------------------------------------------------------------------
    // composite — 1 .. 6 components
    // ------------------------------------------------------------------

    static <B, C, T1> StreamCodec<B, C> composite(
            final StreamCodec<? super B, T1> codec1, final Function<C, T1> getter1,
            final Function<T1, C> factory) {
        return new StreamCodec<>() {
            @Override
            public C decode(final B buffer) {
                final T1 v1 = codec1.decode(buffer);
                return factory.apply(v1);
            }

            @Override
            public void encode(final B buffer, final C value) {
                codec1.encode(buffer, getter1.apply(value));
            }
        };
    }

    static <B, C, T1, T2> StreamCodec<B, C> composite(
            final StreamCodec<? super B, T1> codec1, final Function<C, T1> getter1,
            final StreamCodec<? super B, T2> codec2, final Function<C, T2> getter2,
            final BiFunction<T1, T2, C> factory) {
        return new StreamCodec<>() {
            @Override
            public C decode(final B buffer) {
                final T1 v1 = codec1.decode(buffer);
                final T2 v2 = codec2.decode(buffer);
                return factory.apply(v1, v2);
            }

            @Override
            public void encode(final B buffer, final C value) {
                codec1.encode(buffer, getter1.apply(value));
                codec2.encode(buffer, getter2.apply(value));
            }
        };
    }

    static <B, C, T1, T2, T3> StreamCodec<B, C> composite(
            final StreamCodec<? super B, T1> codec1, final Function<C, T1> getter1,
            final StreamCodec<? super B, T2> codec2, final Function<C, T2> getter2,
            final StreamCodec<? super B, T3> codec3, final Function<C, T3> getter3,
            final Function3<T1, T2, T3, C> factory) {
        return new StreamCodec<>() {
            @Override
            public C decode(final B buffer) {
                final T1 v1 = codec1.decode(buffer);
                final T2 v2 = codec2.decode(buffer);
                final T3 v3 = codec3.decode(buffer);
                return factory.apply(v1, v2, v3);
            }

            @Override
            public void encode(final B buffer, final C value) {
                codec1.encode(buffer, getter1.apply(value));
                codec2.encode(buffer, getter2.apply(value));
                codec3.encode(buffer, getter3.apply(value));
            }
        };
    }

    static <B, C, T1, T2, T3, T4> StreamCodec<B, C> composite(
            final StreamCodec<? super B, T1> codec1, final Function<C, T1> getter1,
            final StreamCodec<? super B, T2> codec2, final Function<C, T2> getter2,
            final StreamCodec<? super B, T3> codec3, final Function<C, T3> getter3,
            final StreamCodec<? super B, T4> codec4, final Function<C, T4> getter4,
            final Function4<T1, T2, T3, T4, C> factory) {
        return new StreamCodec<>() {
            @Override
            public C decode(final B buffer) {
                final T1 v1 = codec1.decode(buffer);
                final T2 v2 = codec2.decode(buffer);
                final T3 v3 = codec3.decode(buffer);
                final T4 v4 = codec4.decode(buffer);
                return factory.apply(v1, v2, v3, v4);
            }

            @Override
            public void encode(final B buffer, final C value) {
                codec1.encode(buffer, getter1.apply(value));
                codec2.encode(buffer, getter2.apply(value));
                codec3.encode(buffer, getter3.apply(value));
                codec4.encode(buffer, getter4.apply(value));
            }
        };
    }

    static <B, C, T1, T2, T3, T4, T5> StreamCodec<B, C> composite(
            final StreamCodec<? super B, T1> codec1, final Function<C, T1> getter1,
            final StreamCodec<? super B, T2> codec2, final Function<C, T2> getter2,
            final StreamCodec<? super B, T3> codec3, final Function<C, T3> getter3,
            final StreamCodec<? super B, T4> codec4, final Function<C, T4> getter4,
            final StreamCodec<? super B, T5> codec5, final Function<C, T5> getter5,
            final Function5<T1, T2, T3, T4, T5, C> factory) {
        return new StreamCodec<>() {
            @Override
            public C decode(final B buffer) {
                final T1 v1 = codec1.decode(buffer);
                final T2 v2 = codec2.decode(buffer);
                final T3 v3 = codec3.decode(buffer);
                final T4 v4 = codec4.decode(buffer);
                final T5 v5 = codec5.decode(buffer);
                return factory.apply(v1, v2, v3, v4, v5);
            }

            @Override
            public void encode(final B buffer, final C value) {
                codec1.encode(buffer, getter1.apply(value));
                codec2.encode(buffer, getter2.apply(value));
                codec3.encode(buffer, getter3.apply(value));
                codec4.encode(buffer, getter4.apply(value));
                codec5.encode(buffer, getter5.apply(value));
            }
        };
    }

    static <B, C, T1, T2, T3, T4, T5, T6> StreamCodec<B, C> composite(
            final StreamCodec<? super B, T1> codec1, final Function<C, T1> getter1,
            final StreamCodec<? super B, T2> codec2, final Function<C, T2> getter2,
            final StreamCodec<? super B, T3> codec3, final Function<C, T3> getter3,
            final StreamCodec<? super B, T4> codec4, final Function<C, T4> getter4,
            final StreamCodec<? super B, T5> codec5, final Function<C, T5> getter5,
            final StreamCodec<? super B, T6> codec6, final Function<C, T6> getter6,
            final Function6<T1, T2, T3, T4, T5, T6, C> factory) {
        return new StreamCodec<>() {
            @Override
            public C decode(final B buffer) {
                final T1 v1 = codec1.decode(buffer);
                final T2 v2 = codec2.decode(buffer);
                final T3 v3 = codec3.decode(buffer);
                final T4 v4 = codec4.decode(buffer);
                final T5 v5 = codec5.decode(buffer);
                final T6 v6 = codec6.decode(buffer);
                return factory.apply(v1, v2, v3, v4, v5, v6);
            }

            @Override
            public void encode(final B buffer, final C value) {
                codec1.encode(buffer, getter1.apply(value));
                codec2.encode(buffer, getter2.apply(value));
                codec3.encode(buffer, getter3.apply(value));
                codec4.encode(buffer, getter4.apply(value));
                codec5.encode(buffer, getter5.apply(value));
                codec6.encode(buffer, getter6.apply(value));
            }
        };
    }
}

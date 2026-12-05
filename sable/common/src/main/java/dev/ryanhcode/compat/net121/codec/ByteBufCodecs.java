package dev.ryanhcode.compat.net121.codec;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * 1.21 {@code net.minecraft.network.codec.ByteBufCodecs} shim for 1.20.1.
 *
 * <p>All constants are typed {@code StreamCodec<ByteBuf, ...>}. {@link io.netty.buffer.ByteBuf} is the
 * supertype of every buffer used by the backport ({@code FriendlyByteBuf},
 * {@code RegistryFriendlyByteBuf}), so each constant satisfies the {@code ? super B} bound in every
 * {@code StreamCodec.composite} call regardless of the composite's buffer type.</p>
 *
 * <p>Reads/writes delegate to {@link FriendlyByteBuf} by wrapping the raw {@link ByteBuf} where vanilla
 * VarInt / NBT helpers are needed. This matches vanilla wire-compat for the value kinds the backport uses
 * (the exact byte layout of {@code list}/{@code map}/{@code optional} is not load-bearing across the
 * client/server split because both sides run this same shim).</p>
 */
public final class ByteBufCodecs {

    private ByteBufCodecs() {
    }

    private static FriendlyByteBuf friendly(final ByteBuf buf) {
        return buf instanceof FriendlyByteBuf fbb ? fbb : new FriendlyByteBuf(buf);
    }

    // ------------------------------------------------------------------
    // Primitive / value constants
    // ------------------------------------------------------------------

    public static final StreamCodec<ByteBuf, Boolean> BOOL = StreamCodec.of(
            (buf, value) -> buf.writeBoolean(value),
            ByteBuf::readBoolean);

    public static final StreamCodec<ByteBuf, Integer> INT = StreamCodec.of(
            (buf, value) -> friendly(buf).writeInt(value),
            buf -> friendly(buf).readInt());

    /** Vanilla 1.21 uses a VarInt for {@code VAR_INT}; the backport only ever references {@code INT}. */
    public static final StreamCodec<ByteBuf, Integer> VAR_INT = StreamCodec.of(
            (buf, value) -> friendly(buf).writeVarInt(value),
            buf -> friendly(buf).readVarInt());

    public static final StreamCodec<ByteBuf, Float> FLOAT = StreamCodec.of(
            (buf, value) -> buf.writeFloat(value),
            ByteBuf::readFloat);

    public static final StreamCodec<ByteBuf, Double> DOUBLE = StreamCodec.of(
            (buf, value) -> buf.writeDouble(value),
            ByteBuf::readDouble);

    public static final StreamCodec<ByteBuf, String> STRING_UTF8 = StreamCodec.of(
            (buf, value) -> friendly(buf).writeUtf(value),
            buf -> friendly(buf).readUtf());

    /** 1.20.5+ upstream member; mirrored here for the ported dimension-physics packets. */
    public static final StreamCodec<ByteBuf, Vector3f> VECTOR3F = StreamCodec.of(
            (buf, value) -> {
                buf.writeFloat(value.x);
                buf.writeFloat(value.y);
                buf.writeFloat(value.z);
            },
            buf -> new Vector3f(buf.readFloat(), buf.readFloat(), buf.readFloat()));

    public static final StreamCodec<ByteBuf, Quaternionf> QUATERNIONF = StreamCodec.of(
            (buf, value) -> {
                buf.writeFloat(value.x);
                buf.writeFloat(value.y);
                buf.writeFloat(value.z);
                buf.writeFloat(value.w);
            },
            buf -> new Quaternionf(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat()));

    // ------------------------------------------------------------------
    // DFU Codec bridge
    // ------------------------------------------------------------------

    private static final String NBT_VALUE_KEY = "v";

    /**
     * Serialize a DFU {@link Codec} over the wire by encoding to NBT and using the vanilla NBT
     * {@code FriendlyByteBuf} helpers. The encoded {@link Tag} is wrapped in a {@link CompoundTag} so it
     * can ride {@code writeNbt(CompoundTag)} even when the codec produces a non-compound tag.
     */
    public static <T> StreamCodec<ByteBuf, T> fromCodec(final Codec<T> codec) {
        return StreamCodec.of(
                (buf, value) -> {
                    final Tag tag = codec.encodeStart(NbtOps.INSTANCE, value)
                            .getOrThrow(false, error -> {
                                throw new IllegalStateException("Failed to encode value with codec: " + error);
                            });
                    final CompoundTag wrapper = new CompoundTag();
                    wrapper.put(NBT_VALUE_KEY, tag);
                    friendly(buf).writeNbt(wrapper);
                },
                buf -> {
                    final CompoundTag wrapper = friendly(buf).readNbt();
                    if (wrapper == null) {
                        throw new IllegalStateException("Failed to read NBT for codec-backed value");
                    }
                    final Tag tag = wrapper.get(NBT_VALUE_KEY);
                    return codec.parse(NbtOps.INSTANCE, tag)
                            .getOrThrow(false, error -> {
                                throw new IllegalStateException("Failed to decode value with codec: " + error);
                            });
                });
    }

    // ------------------------------------------------------------------
    // list — returns a CodecOperation, applied via element.apply(...)
    // ------------------------------------------------------------------

    /** {@code element.apply(ByteBufCodecs.list())} -> {@code StreamCodec<ByteBuf, List<E>>}. */
    public static <E> CodecOperation<ByteBuf, E, List<E>> list() {
        return list(Integer.MAX_VALUE);
    }

    /** {@code element.apply(ByteBufCodecs.list(n))} -> bounded {@code StreamCodec<ByteBuf, List<E>>}. */
    public static <E> CodecOperation<ByteBuf, E, List<E>> list(final int maxSize) {
        return elementCodec -> collectionImpl(ArrayList::new, elementCodec, maxSize);
    }

    // ------------------------------------------------------------------
    // collection — direct factory
    // ------------------------------------------------------------------

    public static <E, C extends Collection<E>> StreamCodec<ByteBuf, C> collection(
            final IntFunction<? extends C> factory,
            final StreamCodec<? super ByteBuf, E> elementCodec) {
        return collection(factory, elementCodec, Integer.MAX_VALUE);
    }

    public static <E, C extends Collection<E>> StreamCodec<ByteBuf, C> collection(
            final IntFunction<? extends C> factory,
            final StreamCodec<? super ByteBuf, E> elementCodec,
            final int maxSize) {
        return new StreamCodec<>() {
            @Override
            public C decode(final ByteBuf buffer) {
                final int size = friendly(buffer).readVarInt();
                if (size > maxSize) {
                    throw new IllegalStateException("Collection size " + size + " exceeds max " + maxSize);
                }
                final C result = factory.apply(size);
                for (int i = 0; i < size; i++) {
                    result.add(elementCodec.decode(buffer));
                }
                return result;
            }

            @Override
            public void encode(final ByteBuf buffer, final C value) {
                friendly(buffer).writeVarInt(value.size());
                for (final E element : value) {
                    elementCodec.encode(buffer, element);
                }
            }
        };
    }

    private static <E> StreamCodec<ByteBuf, List<E>> collectionImpl(
            final IntFunction<List<E>> factory,
            final StreamCodec<ByteBuf, E> elementCodec,
            final int maxSize) {
        return collection(factory, elementCodec, maxSize);
    }

    // ------------------------------------------------------------------
    // map
    // ------------------------------------------------------------------

    public static <K, V, M extends Map<K, V>> StreamCodec<ByteBuf, M> map(
            final IntFunction<? extends M> factory,
            final StreamCodec<? super ByteBuf, K> keyCodec,
            final StreamCodec<? super ByteBuf, V> valueCodec) {
        return map(factory, keyCodec, valueCodec, Integer.MAX_VALUE);
    }

    public static <K, V, M extends Map<K, V>> StreamCodec<ByteBuf, M> map(
            final IntFunction<? extends M> factory,
            final StreamCodec<? super ByteBuf, K> keyCodec,
            final StreamCodec<? super ByteBuf, V> valueCodec,
            final int maxSize) {
        return new StreamCodec<>() {
            @Override
            public M decode(final ByteBuf buffer) {
                final int size = friendly(buffer).readVarInt();
                if (size > maxSize) {
                    throw new IllegalStateException("Map size " + size + " exceeds max " + maxSize);
                }
                final M result = factory.apply(size);
                for (int i = 0; i < size; i++) {
                    final K key = keyCodec.decode(buffer);
                    final V value = valueCodec.decode(buffer);
                    result.put(key, value);
                }
                return result;
            }

            @Override
            public void encode(final ByteBuf buffer, final M value) {
                friendly(buffer).writeVarInt(value.size());
                value.forEach((k, v) -> {
                    keyCodec.encode(buffer, k);
                    valueCodec.encode(buffer, v);
                });
            }
        };
    }

    // ------------------------------------------------------------------
    // optional
    // ------------------------------------------------------------------

    public static <V> StreamCodec<ByteBuf, Optional<V>> optional(
            final StreamCodec<? super ByteBuf, V> elementCodec) {
        return new StreamCodec<>() {
            @Override
            public Optional<V> decode(final ByteBuf buffer) {
                return buffer.readBoolean() ? Optional.of(elementCodec.decode(buffer)) : Optional.empty();
            }

            @Override
            public void encode(final ByteBuf buffer, final Optional<V> value) {
                if (value.isPresent()) {
                    buffer.writeBoolean(true);
                    elementCodec.encode(buffer, value.get());
                } else {
                    buffer.writeBoolean(false);
                }
            }
        };
    }

    // ------------------------------------------------------------------
    // generic value-to-value map (rarely used helper that mirrors vanilla)
    // ------------------------------------------------------------------

    public static <V, S> StreamCodec<ByteBuf, S> map(
            final StreamCodec<ByteBuf, V> base,
            final Function<? super V, ? extends S> to,
            final Function<? super S, ? extends V> from) {
        return base.map(to, from);
    }
}

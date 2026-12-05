package dev.ryanhcode.compat.net121.codec;

/**
 * 1.21 {@code net.minecraft.network.codec.StreamEncoder} shim for 1.20.1.
 *
 * <p>Writes a value of type {@code V} into a buffer of type {@code B}.</p>
 *
 * @param <B> buffer type (usually {@link io.netty.buffer.ByteBuf} or a subtype such as
 *            {@link net.minecraft.network.FriendlyByteBuf})
 * @param <V> value type to encode
 */
@FunctionalInterface
public interface StreamEncoder<B, V> {
    void encode(B buffer, V value);
}

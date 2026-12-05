package dev.ryanhcode.compat.net121.codec;

/**
 * 1.21 {@code net.minecraft.network.codec.StreamDecoder} shim for 1.20.1.
 *
 * <p>Reads a value of type {@code V} from a buffer of type {@code B}.</p>
 *
 * @param <B> buffer type (usually {@link io.netty.buffer.ByteBuf} or a subtype such as
 *            {@link net.minecraft.network.FriendlyByteBuf})
 * @param <V> decoded value type
 */
@FunctionalInterface
public interface StreamDecoder<B, V> {
    V decode(B buffer);
}

package dev.ryanhcode.compat.net121.codec;

/**
 * 1.21 {@code net.minecraft.network.codec.StreamMemberEncoder} shim for 1.20.1.
 *
 * <p>Encodes {@code this}-style: the value is the receiver and writes itself into the buffer.</p>
 */
@FunctionalInterface
public interface StreamMemberEncoder<B, V> {
    void encode(V value, B buffer);
}

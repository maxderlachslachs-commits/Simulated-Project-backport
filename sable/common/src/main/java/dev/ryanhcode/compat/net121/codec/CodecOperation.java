package dev.ryanhcode.compat.net121.codec;

/**
 * 1.21 {@code net.minecraft.network.codec.StreamCodec.CodecOperation} shim for 1.20.1.
 *
 * <p>A transformation from a {@code StreamCodec<B, S>} to a {@code StreamCodec<B, T>}. It is consumed
 * by {@link StreamCodec#apply(CodecOperation)}. This is what {@code ByteBufCodecs.list()} /
 * {@code ByteBufCodecs.list(int)} return, so that a call-site can write
 * {@code element.apply(ByteBufCodecs.list())}.</p>
 *
 * <p>In vanilla 1.21 this is a nested interface {@code StreamCodec.CodecOperation}; here it is a
 * top-level type in the same package. Member references in mod code are unqualified
 * ({@code .apply(...)}) so the relocation is transparent.</p>
 */
@FunctionalInterface
public interface CodecOperation<B, S, T> {
    StreamCodec<B, T> apply(StreamCodec<B, S> codec);
}

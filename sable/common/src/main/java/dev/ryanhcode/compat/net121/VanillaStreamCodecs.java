package dev.ryanhcode.compat.net121;

import dev.ryanhcode.compat.net121.codec.StreamCodec;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Replacements for 1.21 vanilla {@code STREAM_CODEC} fields that do not exist in 1.20.1.
 *
 * <p>Each constant is {@code StreamCodec<ByteBuf, ...>} so it slots into any
 * {@code StreamCodec.composite} regardless of the composite's buffer type (the components are typed
 * {@code ? super B}, and {@code ByteBuf} is a supertype of every buffer used).</p>
 *
 * <p>Member-access rewrite map (apply mechanically to the mod packages):</p>
 * <ul>
 *   <li>{@code BlockPos.STREAM_CODEC}        -> {@code VanillaStreamCodecs.BLOCK_POS}</li>
 *   <li>{@code UUIDUtil.STREAM_CODEC}        -> {@code VanillaStreamCodecs.UUID}</li>
 *   <li>{@code ResourceLocation.STREAM_CODEC}-> {@code VanillaStreamCodecs.RESOURCE_LOCATION}</li>
 *   <li>{@code Direction.STREAM_CODEC}       -> {@code VanillaStreamCodecs.DIRECTION}</li>
 * </ul>
 */
public final class VanillaStreamCodecs {

    private VanillaStreamCodecs() {
    }

    private static FriendlyByteBuf friendly(final ByteBuf buf) {
        return buf instanceof FriendlyByteBuf fbb ? fbb : new FriendlyByteBuf(buf);
    }

    /** Replaces {@code BlockPos.STREAM_CODEC}. Three signed ints (matches {@code FriendlyByteBuf.writeBlockPos}). */
    public static final StreamCodec<ByteBuf, BlockPos> BLOCK_POS = StreamCodec.of(
            (buf, pos) -> {
                buf.writeInt(pos.getX());
                buf.writeInt(pos.getY());
                buf.writeInt(pos.getZ());
            },
            buf -> new BlockPos(buf.readInt(), buf.readInt(), buf.readInt()));

    /** Replaces {@code UUIDUtil.STREAM_CODEC}. Two longs (most significant, least significant). */
    public static final StreamCodec<ByteBuf, UUID> UUID = StreamCodec.of(
            (buf, uuid) -> {
                buf.writeLong(uuid.getMostSignificantBits());
                buf.writeLong(uuid.getLeastSignificantBits());
            },
            buf -> new UUID(buf.readLong(), buf.readLong()));

    /** Replaces {@code ResourceLocation.STREAM_CODEC}. Length-prefixed UTF-8 string. */
    public static final StreamCodec<ByteBuf, ResourceLocation> RESOURCE_LOCATION = StreamCodec.of(
            (buf, id) -> friendly(buf).writeUtf(id.toString()),
            buf -> new ResourceLocation(friendly(buf).readUtf()));

    /** Replaces {@code Direction.STREAM_CODEC}. VarInt of the 3D data value (0..5). */
    public static final StreamCodec<ByteBuf, Direction> DIRECTION = StreamCodec.of(
            (buf, dir) -> friendly(buf).writeVarInt(dir.get3DDataValue()),
            buf -> Direction.from3DDataValue(friendly(buf).readVarInt()));
}

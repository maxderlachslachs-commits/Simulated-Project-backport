package dev.simulated_team.simulated.content.physics_staff;

import io.netty.buffer.ByteBuf;
// 1.20.1: net.minecraft.network.codec.StreamCodec is 1.20.5+; use the sable net121 compat shim.
// CatnipStreamCodecBuilders.ofEnum does not exist in the 1.20.1 Catnip either — hand-rolled below.
import dev.ryanhcode.compat.net121.codec.StreamCodec;

/**
 * An action the player can complete using the physics staff
 */
public enum PhysicsStaffAction {
    STOP_DRAG,
    LOCK,
    START_DRAG;

    // 1.20.1: Catnip enum stream-codec builder replaced with a hand-rolled compat StreamCodec
    // (ordinal as unsigned byte — same wire shape as the 1.21 Catnip enum codec for small enums).
    public static final StreamCodec<ByteBuf, PhysicsStaffAction> STREAM_CODEC = StreamCodec.of(
            (buf, action) -> buf.writeByte(action.ordinal()),
            buf -> PhysicsStaffAction.values()[buf.readUnsignedByte()]);
}

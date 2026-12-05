package dev.ryanhcode.compat.net121.custom;

import net.minecraft.resources.ResourceLocation;

/**
 * 1.21 {@code net.minecraft.network.protocol.common.custom.CustomPacketPayload} shim for 1.20.1.
 *
 * <p>Mod packets implement this and expose their identity via a {@link Type}. The backport uses it as a
 * lightweight marker + id carrier; the actual channel registration is handled by the Veil-shim /
 * Forge {@code SimpleChannel}. Usage seen in code:</p>
 * <pre>{@code
 *   public static final Type<MyPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("my_packet"));
 *   public static final Type<MyPacket> TYPE = new Type<>(Simulated.path("my_packet"));   // inner ref
 *   @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
 * }</pre>
 */
public interface CustomPacketPayload {

    /**
     * Identity of a payload type, keyed by a {@link ResourceLocation}.
     *
     * @param <T> the payload type
     */
    record Type<T extends CustomPacketPayload>(ResourceLocation id) {
    }

    /**
     * The type descriptor for this payload.
     */
    Type<? extends CustomPacketPayload> type();
}

package dev.ryanhcode.compat.net121;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;

/**
 * 1.21 {@code net.minecraft.network.RegistryFriendlyByteBuf} shim for 1.20.1.
 *
 * <p>In 1.21 this is a {@code FriendlyByteBuf} carrying a {@code RegistryAccess} so that registry-aware
 * codecs (e.g. data components) can resolve registries during (de)serialization. None of the backported
 * Sable / Aeronautics packets actually need a {@code RegistryAccess} in 1.20.1, so the registry handle is
 * stored as an opaque {@link Object} and is otherwise ignored. The important property is that this type
 * <b>extends {@link FriendlyByteBuf}</b>, so every existing read/write call and any
 * {@code (RegistryFriendlyByteBuf) buf} cast keeps working, and {@code new RegistryFriendlyByteBuf(buf, null)}
 * compiles.</p>
 */
public class RegistryFriendlyByteBuf extends FriendlyByteBuf {

    @Nullable
    private final Object registryAccess;

    public RegistryFriendlyByteBuf(final ByteBuf source, @Nullable final Object registryAccess) {
        super(source);
        this.registryAccess = registryAccess;
    }

    /**
     * The wrapped registry access (always present as an opaque object; may be {@code null}). 1.20.1 code
     * does not consume this, but the accessor is kept for source compatibility with any call-site that
     * reads {@code buf.registryAccess()}.
     */
    @Nullable
    public Object registryAccess() {
        return this.registryAccess;
    }
}

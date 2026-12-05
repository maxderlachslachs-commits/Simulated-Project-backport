package foundry.veil.api.network;

import foundry.veil.api.network.handler.ClientPacketContext;
import foundry.veil.api.network.handler.PacketContext;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
import dev.ryanhcode.compat.net121.RegistryFriendlyByteBuf;
import dev.ryanhcode.compat.net121.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ServiceLoader;

/**
 * Backport shim for {@code foundry.veil.api.network.VeilPacketManager}.
 *
 * <p>Reimplements the slice of Veil 1.21's packet system actually used by Sable +
 * Aeronautics (~92 call-sites) on top of a platform networking implementation,
 * which on Forge 1.20.1 wraps {@code SimpleChannel}. The platform implementation
 * is resolved via {@link ServiceLoader} (see {@link Network}), keeping the
 * {@code common} module free of Forge types.</p>
 *
 * <p><b>Registration</b> (per mod instance, created via {@link #create(String, String)}):</p>
 * <ul>
 *     <li>{@link #registerServerbound(CustomPacketPayload.Type, StreamCodec, PacketHandler)}</li>
 *     <li>{@link #registerClientbound(CustomPacketPayload.Type, StreamCodec, PacketHandler)}</li>
 * </ul>
 * Call-sites pass {@code Packet::handle} as the handler. Because the payload's
 * {@code handle(SomeContext)} is an instance method, the method reference matches
 * {@link PacketHandler}'s {@code handlePacket(P payload, T ctx)} shape.
 *
 * <p><b>Sending</b> (static {@link PacketSink} factories, then {@code sink.sendPacket(...)}):</p>
 * <ul>
 *     <li>{@link #server()} — client → server.</li>
 *     <li>{@link #player(ServerPlayer)} — server → one player.</li>
 *     <li>{@link #all(MinecraftServer)} — server → all players.</li>
 *     <li>{@link #tracking(Entity)} / {@link #tracking(BlockEntity)} /
 *         {@link #tracking(ServerLevel, BlockPos)} — server → players tracking a target.</li>
 * </ul>
 *
 * <p>NOTE: {@link CustomPacketPayload}, {@link StreamCodec} and
 * {@link RegistryFriendlyByteBuf} are Minecraft 1.21 types absent from vanilla
 * 1.20.1 and must be provided by a separate MC-compat shim — see the report.</p>
 */
public abstract class VeilPacketManager {

    private static Network network;

    // ------------------------------------------------------------------
    // Construction
    // ------------------------------------------------------------------

    /**
     * Creates a packet manager for a mod. The {@code version} is the network
     * protocol version (used by the underlying channel for compatibility checks).
     *
     * @param modId   the owning mod id
     * @param version the protocol version string
     * @return a new packet manager
     */
    public static VeilPacketManager create(String modId, String version) {
        return network().create(modId, version);
    }

    private static Network network() {
        Network n = network;
        if (n == null) {
            n = ServiceLoader.load(Network.class, VeilPacketManager.class.getClassLoader())
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "No VeilPacketManager.Network service found. The platform (forge) " +
                                    "module must register a foundry.veil.api.network.VeilPacketManager$Network service."));
            network = n;
        }
        return n;
    }

    // ------------------------------------------------------------------
    // Registration (instance)
    // ------------------------------------------------------------------

    public abstract <T extends CustomPacketPayload> void registerServerbound(
            CustomPacketPayload.Type<T> id,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            PacketHandler<ServerPacketContext, T> handler);

    public abstract <T extends CustomPacketPayload> void registerServerbound(
            CustomPacketPayload.Type<T> id,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            PacketHandler<ServerPacketContext, T> handler,
            boolean optional);

    public abstract <T extends CustomPacketPayload> void registerClientbound(
            CustomPacketPayload.Type<T> id,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            PacketHandler<ClientPacketContext, T> handler);

    public abstract <T extends CustomPacketPayload> void registerClientbound(
            CustomPacketPayload.Type<T> id,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            PacketHandler<ClientPacketContext, T> handler,
            boolean optional);

    // ------------------------------------------------------------------
    // Sending (static sink factories)
    // ------------------------------------------------------------------

    /** @return a sink that sends to the integrated/dedicated server (client side). */
    public static PacketSink server() {
        return network().server();
    }

    /** @return a sink that sends to a single player. */
    public static PacketSink player(ServerPlayer player) {
        return network().player(player);
    }

    /** @return a sink that sends to all players on the server. */
    public static PacketSink all(MinecraftServer server) {
        return network().all(server);
    }

    /** @return a sink that sends to every player in a level. */
    public static PacketSink level(ServerLevel level) {
        return network().level(level);
    }

    /** @return a sink that sends to players within {@code radius} of a point (optionally excluding one). */
    public static PacketSink around(@Nullable ServerPlayer excluded, ServerLevel level,
                                    double x, double y, double z, double radius) {
        return network().around(excluded, level, x, y, z, radius);
    }

    /** @return a sink that sends to all players tracking the entity. */
    public static PacketSink tracking(Entity entity) {
        return network().tracking(entity);
    }

    /** @return a sink that sends to all players tracking the entity, plus the entity itself if a player. */
    public static PacketSink trackingAndSelf(Entity entity) {
        return network().trackingAndSelf(entity);
    }

    /** @return a sink that sends to players tracking a chunk. */
    public static PacketSink tracking(ServerLevel level, ChunkPos pos) {
        return network().tracking(level, pos);
    }

    /** @return a sink that sends to players tracking the chunk containing a block. */
    public static PacketSink tracking(ServerLevel level, BlockPos pos) {
        return network().tracking(level, pos);
    }

    /** @return a sink that sends to players tracking any chunk in the block range. */
    public static PacketSink tracking(ServerLevel level, BlockPos min, BlockPos max) {
        return network().tracking(level, min, max);
    }

    /** @return a sink that sends to players tracking the block entity's chunk. */
    public static PacketSink tracking(BlockEntity blockEntity) {
        return network().tracking(blockEntity);
    }

    // ------------------------------------------------------------------
    // Nested types
    // ------------------------------------------------------------------

    /**
     * A destination for outbound packets. Mirrors Veil's {@code PacketSink}.
     */
    @FunctionalInterface
    public interface PacketSink {

        /**
         * Sends one or more payloads to this sink. Multiple payloads may be
         * coalesced into a bundle by the platform.
         *
         * @param payloads the payloads to send
         */
        void sendPacket(CustomPacketPayload... payloads);

        /**
         * Sends a fully-formed packet to this sink. Default routes through the
         * platform; Forge impl overrides this.
         *
         * @param packet the packet to send
         */
        default void sendPacket(Packet<?> packet) {
            throw new UnsupportedOperationException("raw Packet sending not supported on this sink");
        }
    }

    /**
     * Functional handler matching upstream {@code PacketHandler}. Call-sites pass
     * {@code Payload::handle} where {@code handle} is an instance method taking
     * the context — that reference resolves to this {@code (payload, ctx)} shape.
     *
     * @param <T> the context type ({@link ServerPacketContext}/{@link ClientPacketContext})
     * @param <P> the payload type
     */
    @FunctionalInterface
    public interface PacketHandler<T extends PacketContext, P extends CustomPacketPayload> {
        void handlePacket(P payload, T ctx);
    }

    /**
     * Platform networking service, resolved via {@link ServiceLoader}. Implemented
     * in the {@code forge} module on top of {@code SimpleChannel}.
     */
    public interface Network {

        VeilPacketManager create(String modId, String version);

        PacketSink server();

        PacketSink player(ServerPlayer player);

        PacketSink all(MinecraftServer server);

        PacketSink level(ServerLevel level);

        PacketSink around(@Nullable ServerPlayer excluded, ServerLevel level,
                          double x, double y, double z, double radius);

        PacketSink tracking(Entity entity);

        PacketSink trackingAndSelf(Entity entity);

        PacketSink tracking(ServerLevel level, ChunkPos pos);

        PacketSink tracking(ServerLevel level, BlockPos pos);

        PacketSink tracking(ServerLevel level, BlockPos min, BlockPos max);

        PacketSink tracking(BlockEntity blockEntity);
    }
}

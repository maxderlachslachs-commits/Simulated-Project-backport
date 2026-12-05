package foundry.veil.forge.network;

import foundry.veil.api.network.VeilPacketManager;
import foundry.veil.api.network.handler.ClientPacketContext;
import foundry.veil.api.network.handler.PacketContext;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.network.FriendlyByteBuf;
import dev.ryanhcode.compat.net121.RegistryFriendlyByteBuf;
import dev.ryanhcode.compat.net121.codec.StreamCodec;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Forge 1.20.1 (Forge 47.x) {@link VeilPacketManager} backed by a per-mod
 * {@link SimpleChannel} using a single ENVELOPE message per direction.
 *
 * <p>Why an envelope: {@code SimpleChannel} indexes outbound messages by their
 * runtime {@link Class}. Every Veil payload shares the {@link CustomPacketPayload}
 * supertype, so registering one message-builder per payload would collide on send.
 * Instead this manager registers exactly two message types ({@link Envelope} for
 * each direction) and multiplexes payloads itself: the wire format is
 * {@code [payloadTypeId : ResourceLocation][body : payload codec]}.</p>
 *
 * <p>This mirrors the effect of Veil 1.21's {@code CustomPacketPayload.Type}
 * dispatch table while staying within 1.20.1's class-keyed {@code SimpleChannel}.</p>
 */
public final class ForgeVeilPacketManager extends VeilPacketManager {

    private static final String CHANNEL_PATH = "veil-shim";

    private final String modId;
    private final SimpleChannel channel;

    // type id -> registered entry (codec + handler + direction)
    private final Map<ResourceLocation, Entry<?>> entries = new HashMap<>();

    ForgeVeilPacketManager(String modId, String version) {
        this.modId = modId;
        this.channel = NetworkRegistry.ChannelBuilder
                .named(new ResourceLocation(modId, CHANNEL_PATH))
                .serverAcceptedVersions(v -> true)
                .clientAcceptedVersions(v -> true)
                .networkProtocolVersion(() -> version)
                .simpleChannel();

        // A SINGLE BIDIRECTIONAL envelope message. Registering Envelope.class TWICE (index 0 PLAY_TO_SERVER +
        // index 1 PLAY_TO_CLIENT) broke serverbound sends: SimpleChannel keys OUTBOUND messages by their runtime
        // Class, and both registrations share Envelope.class, so client->server sends resolved to the clientbound
        // registration. The server then received a PLAY_TO_CLIENT-tagged packet arriving serverbound, and Forge's
        // NetworkHooks rejected it with "Illegal packet received, terminating connection" — which disconnected the
        // player whenever they used the ONLY serverbound gameplay packet (paddling / punching a sub-level).
        // Clientbound worked by luck (its class lookup already hit the clientbound entry). The real per-packet
        // direction is tracked in Entry#direction (set by registerServerbound/registerClientbound), so a single
        // directionless channel message is correct and Forge skips the direction check for it.
        this.channel.messageBuilder(Envelope.class, 0)
                .encoder(Envelope::encode)
                .decoder(buf -> Envelope.decode(this, buf))
                .consumerNetworkThread(this::consume)
                .add();
    }

    @Override
    public <T extends CustomPacketPayload> void registerServerbound(
            CustomPacketPayload.Type<T> id,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            PacketHandler<ServerPacketContext, T> handler) {
        this.registerServerbound(id, codec, handler, false);
    }

    @Override
    public <T extends CustomPacketPayload> void registerServerbound(
            CustomPacketPayload.Type<T> id,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            PacketHandler<ServerPacketContext, T> handler,
            boolean optional) {
        this.put(id, codec, NetworkDirection.PLAY_TO_SERVER,
                (payload, ctx) -> handler.handlePacket(payload, (ServerPacketContext) ctx));
    }

    @Override
    public <T extends CustomPacketPayload> void registerClientbound(
            CustomPacketPayload.Type<T> id,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            PacketHandler<ClientPacketContext, T> handler) {
        this.registerClientbound(id, codec, handler, false);
    }

    @Override
    public <T extends CustomPacketPayload> void registerClientbound(
            CustomPacketPayload.Type<T> id,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            PacketHandler<ClientPacketContext, T> handler,
            boolean optional) {
        this.put(id, codec, NetworkDirection.PLAY_TO_CLIENT,
                (payload, ctx) -> handler.handlePacket(payload, (ClientPacketContext) ctx));
    }

    private <T extends CustomPacketPayload> void put(
            CustomPacketPayload.Type<T> id,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            NetworkDirection direction,
            ForgePacketHandler<T> handler) {
        ResourceLocation typeId = id.id();
        this.entries.put(typeId, new Entry<>(id, codec, direction, handler));
        ForgeChannels.bind(id, this);
    }

    @SuppressWarnings("unchecked")
    <T extends CustomPacketPayload> Entry<T> entry(ResourceLocation typeId) {
        return (Entry<T>) this.entries.get(typeId);
    }

    private void consume(Envelope envelope, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> dispatch(envelope, ctx));
        ctx.setPacketHandled(true);
    }

    @SuppressWarnings("unchecked")
    private <T extends CustomPacketPayload> void dispatch(Envelope envelope, NetworkEvent.Context ctx) {
        Entry<T> entry = (Entry<T>) this.entries.get(envelope.typeId);
        if (entry == null) {
            return;
        }
        T payload = (T) envelope.payload;
        PacketContext context = ForgeContexts.create(entry.direction, ctx);
        entry.handler.handle(payload, context);
    }

    SimpleChannel channel() {
        return this.channel;
    }

    String modId() {
        return this.modId;
    }

    /** A registered payload: its codec, direction and handler. */
    record Entry<T extends CustomPacketPayload>(
            CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            NetworkDirection direction,
            ForgePacketHandler<T> handler) {
    }

    /** Internal handler shape after the side has been resolved. */
    @FunctionalInterface
    interface ForgePacketHandler<T extends CustomPacketPayload> {
        void handle(T payload, PacketContext ctx);
    }

    /**
     * Wire envelope: a payload prefixed with its type id so the receiver can pick
     * the right codec/handler. Outbound the payload is set directly; inbound it is
     * decoded using the manager's registered codec.
     */
    static final class Envelope {
        final ResourceLocation typeId;
        final CustomPacketPayload payload;

        Envelope(CustomPacketPayload payload) {
            this.typeId = payload.type().id();
            this.payload = payload;
        }

        private Envelope(ResourceLocation typeId, CustomPacketPayload payload) {
            this.typeId = typeId;
            this.payload = payload;
        }

        @SuppressWarnings("unchecked")
        void encode(FriendlyByteBuf buf) {
            buf.writeResourceLocation(this.typeId);
            // Find the codec from whichever manager owns this type and write the body.
            ForgeVeilPacketManager owner = (ForgeVeilPacketManager) ForgeChannels.managerFor(this.typeId);
            Entry<CustomPacketPayload> entry = (Entry<CustomPacketPayload>) owner.entry(this.typeId);
            entry.codec().encode(RegistryFriendlyByteBufs.wrap(buf), this.payload);
        }

        static Envelope decode(ForgeVeilPacketManager manager, FriendlyByteBuf buf) {
            ResourceLocation typeId = buf.readResourceLocation();
            Entry<CustomPacketPayload> entry = manager.entry(typeId);
            CustomPacketPayload payload = entry == null ? null
                    : entry.codec().decode(RegistryFriendlyByteBufs.wrap(buf));
            return new Envelope(typeId, payload);
        }
    }
}

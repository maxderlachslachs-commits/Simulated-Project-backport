package foundry.veil.forge.network;

import foundry.veil.api.network.VeilPacketManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Global routing table mapping each registered payload type id to the
 * {@link ForgeVeilPacketManager} that owns it (and thus its {@link SimpleChannel}),
 * plus {@link VeilPacketManager.PacketSink} construction.
 *
 * <p>A {@link VeilPacketManager.PacketSink} can carry payloads from any mod, so on
 * send each payload is routed to its owning channel and wrapped in that manager's
 * {@code Envelope} before {@code channel.send(target, envelope)}.</p>
 */
public final class ForgeChannels {

    private static final Map<ResourceLocation, ForgeVeilPacketManager> OWNERS = new ConcurrentHashMap<>();

    private ForgeChannels() {
    }

    static void bind(CustomPacketPayload.Type<?> type, ForgeVeilPacketManager manager) {
        OWNERS.put(type.id(), manager);
    }

    static ForgeVeilPacketManager managerFor(ResourceLocation typeId) {
        ForgeVeilPacketManager manager = OWNERS.get(typeId);
        if (manager == null) {
            throw new IllegalStateException("Payload type " + typeId
                    + " was never registered with a VeilPacketManager.");
        }
        return manager;
    }

    private static SimpleChannel channelFor(CustomPacketPayload payload) {
        return managerFor(payload.type().id()).channel();
    }

    // ------------------------------------------------------------------
    // Sinks
    // ------------------------------------------------------------------

    static VeilPacketManager.PacketSink sink(PacketDistributor.PacketTarget target) {
        return new TargetSink(target);
    }

    static VeilPacketManager.PacketSink rangeSink(ServerLevel level, BlockPos min, BlockPos max) {
        List<PacketDistributor.PacketTarget> targets = new ArrayList<>();
        int minX = Math.min(min.getX(), max.getX()) >> 4;
        int maxX = Math.max(min.getX(), max.getX()) >> 4;
        int minZ = Math.min(min.getZ(), max.getZ()) >> 4;
        int maxZ = Math.max(min.getZ(), max.getZ()) >> 4;
        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                ChunkPos pos = new ChunkPos(cx, cz);
                targets.add(PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunk(pos.x, pos.z)));
            }
        }
        return new MultiTargetSink(targets);
    }

    private record TargetSink(PacketDistributor.PacketTarget target) implements VeilPacketManager.PacketSink {
        @Override
        public void sendPacket(CustomPacketPayload... payloads) {
            // Upstream sends the multi-payload sends of the snapshot path as ONE ClientboundBundlePacket, built at
            // the call site: SubLevelTrackingSystem (1.21) does
            //     player.connection.send(new ClientboundBundlePacket(List.of(
            //             new ClientboundCustomPayloadPacket(new ClientboundSableSnapshotInfoDualPacket(...)),
            //             new ClientboundCustomPayloadPacket(new ClientboundSableSnapshotDualPacket(...)))));
            // 1.20.1 has no protocol.common.ClientboundCustomPayloadPacket taking a CustomPacketPayload, so the
            // backport's call site hands both payloads to the sink instead and the bundle is rebuilt here, where
            // the owning SimpleChannel can turn each payload into a vanilla packet.
            if (payloads.length > 1 && this.bundleable()) {
                final List<Packet<?>> vanilla = new ArrayList<>(payloads.length);

                for (final CustomPacketPayload payload : payloads) {
                    vanilla.add(channelFor(payload).toVanillaPacket(
                            new ForgeVeilPacketManager.Envelope(payload), NetworkDirection.PLAY_TO_CLIENT));
                }

                @SuppressWarnings("unchecked")
                final Iterable<Packet<ClientGamePacketListener>> bundle =
                        (Iterable<Packet<ClientGamePacketListener>>) (Iterable<?>) vanilla;

                this.target.send(new ClientboundBundlePacket(bundle));
                return;
            }

            for (CustomPacketPayload payload : payloads) {
                channelFor(payload).send(this.target, new ForgeVeilPacketManager.Envelope(payload));
            }
        }

        /**
         * Bundles are a clientbound-only packet, so a serverbound sink must keep sending one message at a time.
         */
        private boolean bundleable() {
            return this.target.getDirection() != NetworkDirection.PLAY_TO_SERVER;
        }

        @Override
        public void sendPacket(Packet<?> packet) {
            this.target.send(packet);
        }
    }

    private record MultiTargetSink(List<PacketDistributor.PacketTarget> targets) implements VeilPacketManager.PacketSink {
        @Override
        public void sendPacket(CustomPacketPayload... payloads) {
            for (CustomPacketPayload payload : payloads) {
                SimpleChannel channel = channelFor(payload);
                ForgeVeilPacketManager.Envelope envelope = new ForgeVeilPacketManager.Envelope(payload);
                for (PacketDistributor.PacketTarget target : this.targets) {
                    channel.send(target, envelope);
                }
            }
        }

        @Override
        public void sendPacket(Packet<?> packet) {
            for (PacketDistributor.PacketTarget target : this.targets) {
                target.send(packet);
            }
        }
    }
}

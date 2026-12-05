package dev.simulated_team.simulated.network.packets.physics_staff;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.SimulatedClient;
import foundry.veil.api.network.handler.PacketContext;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
// 1.20.1: RegistryFriendlyByteBuf/StreamCodec/ByteBufCodecs/CustomPacketPayload are 1.20.5+ types and
// CatnipStreamCodecBuilders is a 1.21 catnip API; use the sable net121 compat shims.
import dev.ryanhcode.compat.net121.RegistryFriendlyByteBuf;
import dev.ryanhcode.compat.net121.VanillaStreamCodecs;
import dev.ryanhcode.compat.net121.codec.ByteBufCodecs;
import dev.ryanhcode.compat.net121.codec.StreamCodec;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class PhysicsStaffLocksPacket implements CustomPacketPayload {

    public static Type<PhysicsStaffLocksPacket> TYPE = new Type<>(Simulated.path("physics_staff_locks"));

    // 1.20.1: ResourceKey.streamCodec is 1.20.5+; encode the key's location (same wire shape).
    private static final StreamCodec<ByteBuf, ResourceKey<Level>> DIMENSION_CODEC = VanillaStreamCodecs.RESOURCE_LOCATION.map(
            location -> ResourceKey.create(Registries.DIMENSION, location), ResourceKey::location);

    public static final StreamCodec<RegistryFriendlyByteBuf, PhysicsStaffLocksPacket> CODEC = StreamCodec.composite(
            DIMENSION_CODEC, packet -> packet.dimension,
            // 1.20.1: CatnipStreamCodecBuilders.list / UUIDUtil.STREAM_CODEC do not exist; compat equivalents.
            VanillaStreamCodecs.UUID.apply(ByteBufCodecs.list()), packet -> packet.locks,
            PhysicsStaffLocksPacket::new
    );

    protected final List<UUID> locks;
    private final ResourceKey<Level> dimension;

    public PhysicsStaffLocksPacket(final ResourceKey<Level> dimension, final Collection<UUID> locks) {
        this.dimension = dimension;
        this.locks = new ObjectArrayList<>(locks);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final PacketContext context) {
        SimulatedClient.PHYSICS_STAFF_CLIENT_HANDLER.setLocks(this.dimension, this.locks);
    }
}

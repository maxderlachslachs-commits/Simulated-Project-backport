package dev.simulated_team.simulated.network.packets.physics_staff;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.SimulatedClient;
import dev.simulated_team.simulated.util.SimCodecUtil;
import foundry.veil.api.network.handler.PacketContext;
import io.netty.buffer.ByteBuf;
import net.createmod.catnip.data.Pair;
// 1.20.1: RegistryFriendlyByteBuf/StreamCodec/ByteBufCodecs/CustomPacketPayload are 1.20.5+ types and
// CatnipStreamCodecBuilders/Pair.streamCodec are 1.21 catnip APIs; use the sable net121 compat shims.
import dev.ryanhcode.compat.net121.RegistryFriendlyByteBuf;
import dev.ryanhcode.compat.net121.VanillaStreamCodecs;
import dev.ryanhcode.compat.net121.codec.ByteBufCodecs;
import dev.ryanhcode.compat.net121.codec.StreamCodec;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.joml.Vector3d;

import java.util.List;
import java.util.UUID;

public record PhysicsStaffDragSessionsPacket(ResourceKey<Level> dimension, List<Pair<UUID, Vector3d>> sessions) implements CustomPacketPayload {
    public static Type<PhysicsStaffDragSessionsPacket> TYPE = new Type<>(Simulated.path("physics_staff_drag_sessions"));

    // 1.20.1: ResourceKey.streamCodec is 1.20.5+; encode the key's location (same wire shape).
    private static final StreamCodec<ByteBuf, ResourceKey<Level>> DIMENSION_CODEC = VanillaStreamCodecs.RESOURCE_LOCATION.map(
            location -> ResourceKey.create(Registries.DIMENSION, location), ResourceKey::location);

    // 1.20.1: catnip Pair.streamCodec does not exist; same first-then-second wire shape via composite.
    private static final StreamCodec<ByteBuf, Pair<UUID, Vector3d>> SESSION_CODEC = StreamCodec.composite(
            VanillaStreamCodecs.UUID, Pair::getFirst,
            SimCodecUtil.STREAM_VECTOR3D, Pair::getSecond,
            Pair::of);

    public static final StreamCodec<RegistryFriendlyByteBuf, PhysicsStaffDragSessionsPacket> CODEC = StreamCodec.composite(
            DIMENSION_CODEC, i -> i.dimension,
            // 1.20.1: CatnipStreamCodecBuilders.list -> compat list operation (VarInt count + elements).
            SESSION_CODEC.apply(ByteBufCodecs.list()), i -> i.sessions,
            PhysicsStaffDragSessionsPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final PacketContext context) {
        SimulatedClient.PHYSICS_STAFF_CLIENT_HANDLER.setServerDragSessions(this.dimension, this.sessions);
    }
}

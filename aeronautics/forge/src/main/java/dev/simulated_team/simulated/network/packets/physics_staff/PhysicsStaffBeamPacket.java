package dev.simulated_team.simulated.network.packets.physics_staff;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.SimulatedClient;
import dev.simulated_team.simulated.util.SimCodecUtil;
import foundry.veil.api.network.handler.PacketContext;
import io.netty.buffer.ByteBuf;
// 1.20.1: StreamCodec/CustomPacketPayload are 1.20.5+ types; use the sable net121 compat shims.
import dev.ryanhcode.compat.net121.VanillaStreamCodecs;
import dev.ryanhcode.compat.net121.codec.StreamCodec;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;
import net.minecraft.world.level.Level;
import org.joml.Vector3d;

import java.util.UUID;

public class PhysicsStaffBeamPacket implements CustomPacketPayload {

    public static final StreamCodec<ByteBuf, PhysicsStaffBeamPacket> CODEC = StreamCodec.composite(
            // 1.20.1: UUIDUtil.STREAM_CODEC does not exist; compat constant matches its wire shape.
            VanillaStreamCodecs.UUID, packet -> packet.uuid,
            SimCodecUtil.STREAM_VECTOR3D, packet -> packet.start,
            SimCodecUtil.STREAM_VECTOR3D, packet -> packet.end,
            PhysicsStaffBeamPacket::new
    );
    public static Type<PhysicsStaffBeamPacket> TYPE = new Type<>(Simulated.path("physics_staff_beam"));
    private final UUID uuid;
    private final Vector3d start;
    private final Vector3d end;

    public PhysicsStaffBeamPacket(final UUID uuid, final Vector3d start, final Vector3d end) {
        this.uuid = uuid;
        this.start = start;
        this.end = end;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final PacketContext context) {
        final Level level = context.level();

        SimulatedClient.PHYSICS_STAFF_CLIENT_HANDLER.updateBeam(level,
                this.uuid,
                Sable.HELPER.projectOutOfSubLevel(level, JOMLConversion.toMojang(this.start)),
                JOMLConversion.toMojang(this.end));
    }
}

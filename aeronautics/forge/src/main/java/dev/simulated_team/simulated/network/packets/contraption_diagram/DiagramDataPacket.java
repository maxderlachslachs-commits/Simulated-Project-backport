package dev.simulated_team.simulated.network.packets.contraption_diagram;

import dev.ryanhcode.sable.api.physics.force.ForceGroup;
import dev.ryanhcode.sable.api.physics.force.QueuedForceGroup;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.entities.diagram.screen.DiagramScreen;
import dev.simulated_team.simulated.util.SimCodecUtil;
import foundry.veil.api.network.handler.ClientPacketContext;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
// 1.20.1: RegistryFriendlyByteBuf/StreamCodec/ByteBufCodecs/CustomPacketPayload are 1.20.5+ types;
// use the sable net121 compat shims.
import dev.ryanhcode.compat.net121.RegistryFriendlyByteBuf;
import dev.ryanhcode.compat.net121.codec.ByteBufCodecs;
import dev.ryanhcode.compat.net121.codec.StreamCodec;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;

import java.util.List;
import java.util.Map;

public record DiagramDataPacket(Map<ForceGroup, List<QueuedForceGroup.PointForce>> forces, double mass) implements CustomPacketPayload {
    public static final Type<DiagramDataPacket> TYPE = new Type<>(Simulated.path("diagram_data"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DiagramDataPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.map(Object2ObjectOpenHashMap::new, SimCodecUtil.STREAM_FORCE_GROUP, SimCodecUtil.STREAM_POINT_FORCE.apply(ByteBufCodecs.list())), DiagramDataPacket::forces,
            ByteBufCodecs.DOUBLE, DiagramDataPacket::mass,
            DiagramDataPacket::new
    );

    public void handle(final ClientPacketContext context) {
        handle(this);
    }

    private static void handle(final DiagramDataPacket packet) {
        final Minecraft minecraft = Minecraft.getInstance();
        final Screen screen = minecraft.screen;

        if (screen instanceof final DiagramScreen diagramScreen) {
            diagramScreen.updateData(packet);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

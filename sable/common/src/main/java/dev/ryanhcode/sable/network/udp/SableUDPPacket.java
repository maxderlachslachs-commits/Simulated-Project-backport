package dev.ryanhcode.sable.network.udp;

import io.netty.channel.ChannelPipeline;
import io.netty.handler.flow.FlowControlHandler;
import net.minecraft.network.Varint21FrameDecoder;
import net.minecraft.network.Varint21LengthFieldPrepender;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

import java.net.InetSocketAddress;

public interface SableUDPPacket {

    // 1.20.1: no BandwidthDebugMonitor / NoOpFrameEncoder / NoOpFrameDecoder / MonitorFrameDecoder.
    // 1.20.1's Varint21FrameDecoder / Varint21LengthFieldPrepender are no-arg, and even in-memory
    // channels run the full Varint21 pipeline, so `memoryOnly` has no separate codec path here.
    static void configureSerialization(final ChannelPipeline pipeline, final PacketFlow flow, final boolean memoryOnly) {
        pipeline.addLast("splitter", new Varint21FrameDecoder())
                .addLast(new FlowControlHandler())
                .addLast("decoder", new SableUDPPacketDecoder())
                .addLast("prepender", new Varint21LengthFieldPrepender())
                .addLast("encoder", new SableUDPPacketEncoder());
    }

    static void configureInMemoryPipeline(final ChannelPipeline channelPipeline, final PacketFlow arg) {
        configureSerialization(channelPipeline, arg, true);
    }

    SableUDPPacketType getType();

    default void handleClient(final Level level) {

    }

    default void handleServer(final MinecraftServer server, final InetSocketAddress sender) {

    }
}

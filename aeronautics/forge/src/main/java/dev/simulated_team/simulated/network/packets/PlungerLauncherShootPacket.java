package dev.simulated_team.simulated.network.packets;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.SimulatedClient;
import dev.simulated_team.simulated.content.items.plunger_launcher.PlungerLauncherItemRenderer;
import foundry.veil.api.network.handler.PacketContext;
import io.netty.buffer.ByteBuf;
// 1.20.1: StreamCodec/CustomPacketPayload are 1.20.5+ types; use the sable net121 compat shims.
import dev.ryanhcode.compat.net121.codec.ByteBufCodecs;
import dev.ryanhcode.compat.net121.codec.StreamCodec;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;

public class PlungerLauncherShootPacket implements CustomPacketPayload {

    public static Type<PlungerLauncherShootPacket> TYPE = new Type<>(Simulated.path("plunger_launcher_shoot"));

    // 1.20.1: CatnipStreamCodecs.HAND is Catnip-for-1.21 only; inline an equivalent enum codec
    // (wire shape only needs to agree between the two sides of this backport).
    private static final StreamCodec<ByteBuf, InteractionHand> HAND_CODEC = ByteBufCodecs.VAR_INT.map(
            (ordinal) -> InteractionHand.values()[ordinal],
            InteractionHand::ordinal
    );

    public static final StreamCodec<ByteBuf, PlungerLauncherShootPacket> CODEC = StreamCodec.composite(
            HAND_CODEC, packet -> packet.hand,
            PlungerLauncherShootPacket::new
    );

    protected final InteractionHand hand;

    public PlungerLauncherShootPacket(final InteractionHand hand) {
        this.hand = hand;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(final PacketContext context) {
        final Entity renderViewEntity = Minecraft.getInstance().getCameraEntity();
        if (renderViewEntity == null) {
            return;
        }

        final PlungerLauncherItemRenderer.RenderHandler handler = SimulatedClient.PLUNGER_LAUNCHER_RENDER_HANDLER;
        handler.basicShoot(this.hand);
        handler.playSound(this.hand, context.player().position());
    }
}

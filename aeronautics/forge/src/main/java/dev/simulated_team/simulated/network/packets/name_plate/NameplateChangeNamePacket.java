package dev.simulated_team.simulated.network.packets.name_plate;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.nameplate.NameplateBlockEntity;
import foundry.veil.api.network.handler.ServerPacketContext;
import net.minecraft.core.BlockPos;
// 1.20.1: RegistryFriendlyByteBuf/StreamCodec/ByteBufCodecs/CustomPacketPayload are 1.20.5+ types;
// use the sable net121 compat shims.
import dev.ryanhcode.compat.net121.RegistryFriendlyByteBuf;
import dev.ryanhcode.compat.net121.VanillaStreamCodecs;
import dev.ryanhcode.compat.net121.codec.ByteBufCodecs;
import dev.ryanhcode.compat.net121.codec.StreamCodec;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public record NameplateChangeNamePacket(BlockPos controllerPos, @Nullable String name) implements CustomPacketPayload {

    public static Type<NameplateChangeNamePacket> TYPE = new Type<>(Simulated.path("nameplate_change_name"));

    public static StreamCodec<RegistryFriendlyByteBuf, NameplateChangeNamePacket> CODEC = StreamCodec.composite(
            // 1.20.1: BlockPos.STREAM_CODEC does not exist; compat constant matches its wire shape.
            VanillaStreamCodecs.BLOCK_POS, NameplateChangeNamePacket::controllerPos,
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8), (packet) -> Optional.ofNullable(packet.name()),
            NameplateChangeNamePacket::fromCodec);

    public static NameplateChangeNamePacket fromCodec(final BlockPos controllerPos, final Optional<String> name) {
        return new NameplateChangeNamePacket(controllerPos, name.orElse(null));
    }

    public void handle(final ServerPacketContext context) {
        final Level level = context.level();
        if (level.getBlockEntity(this.controllerPos()) instanceof final NameplateBlockEntity nbe && nbe.allowsEditing()) {
            nbe.setName(this.name, true, context.player());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

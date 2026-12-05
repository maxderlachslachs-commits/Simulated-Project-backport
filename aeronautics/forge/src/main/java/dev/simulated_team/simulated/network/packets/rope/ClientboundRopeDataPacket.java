package dev.simulated_team.simulated.network.packets.rope;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.ryanhcode.sable.util.SableBufferUtils;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;
import foundry.veil.api.network.handler.ClientPacketContext;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
// 1.20.1: RegistryFriendlyByteBuf/StreamCodec/CustomPacketPayload are 1.20.5+ types; use the sable
// net121 compat shims (the compat buffer extends FriendlyByteBuf, so read/write calls are unchanged).
import dev.ryanhcode.compat.net121.RegistryFriendlyByteBuf;
import dev.ryanhcode.compat.net121.codec.StreamCodec;
import dev.ryanhcode.compat.net121.custom.CustomPacketPayload;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.List;
import java.util.UUID;

public record ClientboundRopeDataPacket(int interpolationTick, BlockPos ownerPos,
                                        UUID uuid, List<Vector3d> points,
                                        @Nullable BlockPos startAttachmentPos,
                                        @Nullable BlockPos endAttachmentPos) implements CustomPacketPayload {
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundRopeDataPacket> CODEC = StreamCodec.of((buf, value) -> value.write(buf), ClientboundRopeDataPacket::read);
    public static Type<ClientboundRopeDataPacket> TYPE = new Type<>(Simulated.path("rope_data"));

    private static ClientboundRopeDataPacket read(final RegistryFriendlyByteBuf buf) {
        final int interpolationTick = buf.readInt();
        final BlockPos ownerPos = buf.readBlockPos();
        final UUID uuid = buf.readUUID();

        final int size = buf.readInt();
        final List<Vector3d> points = new ObjectArrayList<>(size);
        for (int i = 0; i < size; i++) {
            points.add(SableBufferUtils.read(buf, new Vector3d()));
        }

        final BlockPos startAttachment = buf.readBoolean() ? buf.readBlockPos() : null;
        final BlockPos endAttachment = buf.readBoolean() ? buf.readBlockPos() : null;

        return new ClientboundRopeDataPacket(interpolationTick, ownerPos, uuid, points, startAttachment, endAttachment);
    }

    private void write(final RegistryFriendlyByteBuf buf) {
        buf.writeInt(this.interpolationTick);
        buf.writeBlockPos(this.ownerPos);
        buf.writeUUID(this.uuid);

        buf.writeInt(this.points.size());
        for (final Vector3dc point : this.points) {
            SableBufferUtils.write(buf, point);
        }

        buf.writeBoolean(this.startAttachmentPos != null);
        if (this.startAttachmentPos != null) {
            buf.writeBlockPos(this.startAttachmentPos);
        }

        buf.writeBoolean(this.endAttachmentPos != null);
        if (this.endAttachmentPos != null) {
            buf.writeBlockPos(this.endAttachmentPos);
        }
    }


    public void handle(final ClientPacketContext context) {
        final LocalPlayer player = context.player();
        final Level level = player.level();

        final BlockEntity blockEntity = level.getBlockEntity(this.ownerPos);

        // logs, the server tracking plugin isn't sending; if this logs be=false, the owner BE isn't resolvable at

        if (!(blockEntity instanceof final SmartBlockEntity smartBlockEntity)) {
            return;
        }

        final RopeStrandHolderBehavior ropeHolder = smartBlockEntity.getBehaviour(RopeStrandHolderBehavior.TYPE);

        if (ropeHolder == null) {
            return;
        }

        ropeHolder.receiveClientStrand(this.interpolationTick, this.points, this.uuid, this.startAttachmentPos, this.endAttachmentPos);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

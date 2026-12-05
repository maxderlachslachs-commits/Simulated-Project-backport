package dev.simulated_team.simulated.network.packets.linked_typewriter;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterBlockEntity;
import dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterEntries;
import dev.simulated_team.simulated.data.advancements.SimAdvancements;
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
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.HashMap;
import java.util.Map;

public record TypewriterKeySavePacket(Map<Integer, LinkedTypewriterEntries.KeyboardEntry> changedKeys, BlockPos pos,
                                      boolean clearAll) implements CustomPacketPayload {

    public static final Type<TypewriterKeySavePacket> TYPE = new Type<>(Simulated.path("linked_typewriter_save"));

    // 1.20.1: the compat ByteBufCodecs.map is fixed to ByteBuf while KeyboardEntry.STREAM_CODEC rides the
    // (compat) RegistryFriendlyByteBuf, so assemble the map codec by hand — VarInt size followed by
    // (int key, entry) pairs, the same wire shape as the 1.21 ByteBufCodecs.map call.
    private static final StreamCodec<RegistryFriendlyByteBuf, Map<Integer, LinkedTypewriterEntries.KeyboardEntry>> CHANGED_KEYS_CODEC = StreamCodec.of(
            (buf, map) -> {
                buf.writeVarInt(map.size());
                map.forEach((key, entry) -> {
                    buf.writeInt(key);
                    LinkedTypewriterEntries.KeyboardEntry.STREAM_CODEC.encode(buf, entry);
                });
            },
            buf -> {
                final int size = buf.readVarInt();
                final Map<Integer, LinkedTypewriterEntries.KeyboardEntry> map = new HashMap<>(size);
                for (int i = 0; i < size; i++) {
                    map.put(buf.readInt(), LinkedTypewriterEntries.KeyboardEntry.STREAM_CODEC.decode(buf));
                }
                return map;
            });

    public static final StreamCodec<RegistryFriendlyByteBuf, TypewriterKeySavePacket> CODEC = StreamCodec.composite(
            CHANGED_KEYS_CODEC, TypewriterKeySavePacket::changedKeys,
            // 1.20.1: BlockPos.STREAM_CODEC does not exist; compat constant matches its wire shape.
            VanillaStreamCodecs.BLOCK_POS, TypewriterKeySavePacket::pos,
            ByteBufCodecs.BOOL, TypewriterKeySavePacket::clearAll,
            TypewriterKeySavePacket::new);

    public TypewriterKeySavePacket(final LinkedTypewriterEntries keys, final BlockPos pos, final boolean clearAll) {
        this(keys.getKeyMap(), pos, clearAll);
    }


    public void handle(final ServerPacketContext context) {
        final Level level = context.level();

        final BlockEntity be = level.getBlockEntity(this.pos);
        if (be instanceof final LinkedTypewriterBlockEntity lbe) {
            // make sure all entries have a valid pos
            for (final LinkedTypewriterEntries.KeyboardEntry entry : this.changedKeys.values()) {
                entry.setLocation(this.pos);
            }

            lbe.getTypewriterEntries().clearAll();
            if (!this.clearAll) {
                lbe.getTypewriterEntries().addAll(this.changedKeys);
            }

            if (lbe.getTypewriterEntries().getSize() >= 26) {
                SimAdvancements.I_PAID_FOR_THE_WHOLE_TYPEWRITER.awardTo(context.player());
            }

            lbe.setChanged();
            lbe.sendData();
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

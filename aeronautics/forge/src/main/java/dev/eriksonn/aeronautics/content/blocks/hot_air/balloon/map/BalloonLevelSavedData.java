package dev.eriksonn.aeronautics.content.blocks.hot_air.balloon.map;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import dev.eriksonn.aeronautics.content.blocks.hot_air.balloon.Balloon;
import dev.eriksonn.aeronautics.content.blocks.hot_air.balloon.ServerBalloon;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class BalloonLevelSavedData extends SavedData {
    public static final String ID = "aeronautics_unloaded_balloons";
    public static Codec<List<SavedBalloon>> CODEC = Codec.list(SavedBalloon.CODEC);

    private Level level;

    // 1.20.1: SavedData load hooks take only the tag (no HolderLookup.Provider before 1.20.5).
    private static BalloonLevelSavedData create(final ServerLevel level, final CompoundTag tag) {
        final BalloonLevelSavedData sd = new BalloonLevelSavedData();

        if (tag.contains(ID)) {
            final DataResult<Pair<List<SavedBalloon>, Tag>> result = CODEC.decode(NbtOps.INSTANCE, tag.getList(ID, Tag.TAG_COMPOUND));

            final BalloonMap map = BalloonMap.MAP.get(level);
            // 1.20.1: DataResult#ifSuccess is 1.20.5+; result() Optional matches.
            result.result().ifPresent(x -> map.getUnloadedBalloons().addAll(x.getFirst()));
        }
        return sd;
    }

    public static BalloonLevelSavedData get(final ServerLevel level) {
        // 1.20.1: no SavedData.Factory; computeIfAbsent takes (loader, constructor, id).
        final BalloonLevelSavedData data = level.getChunkSource().getDataStorage().computeIfAbsent(
                nbt -> create(level, nbt),
                BalloonLevelSavedData::new,
                BalloonLevelSavedData.ID);
        data.level = level;

        return data;
    }

    // 1.20.1: SavedData#save takes only the tag.
    @Override
    public @NotNull CompoundTag save(final CompoundTag tag) {
        final BalloonMap map = BalloonMap.MAP.get(this.level);
        final ObjectArrayList<SavedBalloon> list = new ObjectArrayList<>(map.getUnloadedBalloons());

        for (final Balloon balloon : map.getBalloons()) {
            list.add(BalloonMap.saveBalloon((ServerBalloon) balloon));
        }

        final DataResult<Tag> result = CODEC.encodeStart(NbtOps.INSTANCE, list);
        // 1.20.1: DataResult#ifSuccess is 1.20.5+; result() Optional matches.
        result.result().ifPresent(data -> tag.put(ID, data));

        return tag;
    }
}

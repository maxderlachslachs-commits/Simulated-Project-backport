package dev.eriksonn.aeronautics.api.levitite_blend_crystallization;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public class CrystallizationWorldSaveData extends SavedData {
	public static final String ID = "aeronautics_levitite_data";

	Level level;

	// 1.20.1: SavedData#save takes only the tag (no HolderLookup.Provider before 1.20.5).
	@Override
	public CompoundTag save(CompoundTag tag) {
		ListTag list = new ListTag();
		LevititeCrystallizerManager.saveData(list, level);
		tag.put("Levitite Manager Data", list);

		return tag;
	}

	public static CrystallizationWorldSaveData load(ServerLevel level, CompoundTag tag) {
		CrystallizationWorldSaveData data = new CrystallizationWorldSaveData();
		data.level = level;

		LevititeCrystallizerManager.loadData(tag, level);

		return data;
	}

	public static CrystallizationWorldSaveData get(ServerLevel level) {
		// 1.20.1: no SavedData.Factory; computeIfAbsent takes (loader, constructor, id).
		CrystallizationWorldSaveData data = level.getChunkSource().getDataStorage().computeIfAbsent(
				nbt -> load(level, nbt),
				CrystallizationWorldSaveData::new,
				CrystallizationWorldSaveData.ID);

		data.level = level;
		return data;
	}
}

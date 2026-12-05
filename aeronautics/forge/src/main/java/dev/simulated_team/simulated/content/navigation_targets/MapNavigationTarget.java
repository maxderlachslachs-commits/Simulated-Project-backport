package dev.simulated_team.simulated.content.navigation_targets;

import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import dev.simulated_team.simulated.content.blocks.nav_table.navigation_target.NavigationTarget;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapBanner;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

public class MapNavigationTarget implements NavigationTarget {

	// 1.20.1: MapDecoration.Type is an enum (no MAP_DECORATION_TYPE registry/tags), so the
	// simulated:nav_table_findable tag is hardcoded here. Village/temple/hut/trial types are 1.20.5+.
	private static final Set<MapDecoration.Type> NAV_TABLE_FINDABLE = EnumSet.of(
			MapDecoration.Type.MANSION,
			MapDecoration.Type.MONUMENT,
			MapDecoration.Type.RED_X);

	@Override
	public @Nullable Vec3 getTarget(final NavTableBlockEntity navBE, final ItemStack self) {
		final Level level = navBE.getLevel();
		final Vec3 pos = navBE.getProjectedSelfPos();
		return getNearestDecorationPos(level, pos, self);
	}


	private static Vec3 getNearestDecorationPos(final Level level, final Vec3 pos, final ItemStack stack) {
		// 1.20.1: MAP_DECORATIONS component -> stack tag "Decorations" (world-space doubles); MAP_ID -> MapItem.getMapId
		final CompoundTag tag = stack.getTag();
		final Integer mapId = MapItem.getMapId(stack);
		if(tag != null && tag.contains("Decorations", Tag.TAG_LIST) && mapId != null) {

			double closestDist = Double.POSITIVE_INFINITY;
			Vec3 closestPos = null;
			final ListTag decorations = tag.getList("Decorations", Tag.TAG_COMPOUND);
			for (int i = 0; i < decorations.size(); i++) {
				final CompoundTag decoration = decorations.getCompound(i);
				final MapDecoration.Type type = MapDecoration.Type.byIcon(decoration.getByte("type"));
				if(!NAV_TABLE_FINDABLE.contains(type))
					continue;

				final double decorationX = decoration.getDouble("x");
				final double decorationZ = decoration.getDouble("z");
				final double dist = pos.distanceToSqr(decorationX, pos.y(), decorationZ);
				if(dist < closestDist) {
					closestPos = new Vec3(decorationX, pos.y(), decorationZ);
					closestDist = dist;
				}
			}

			final MapItemSavedData mapData = level.getMapData(MapItem.makeKey(mapId)); // 1.20.1: string-keyed map data
			if (mapData != null) {
				final Collection<MapBanner> banners = mapData.getBanners();
				for (final MapBanner banner : banners) {
					final Vec3 bannerPos = banner.getPos().getCenter(); // 1.20.1: getPos() instead of record accessor
					final double dist = pos.distanceToSqr(bannerPos.x(), pos.y(), bannerPos.z());
					if(dist < closestDist) {
						closestPos = bannerPos;
						closestDist = dist;
					}
				}
			}

			return closestPos;
		}

		return null;
	}
}

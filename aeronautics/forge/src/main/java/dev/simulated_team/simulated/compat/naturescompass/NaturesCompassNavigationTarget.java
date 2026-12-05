package dev.simulated_team.simulated.compat.naturescompass;

import com.chaosthedude.naturescompass.NaturesCompass;
import com.chaosthedude.naturescompass.items.NaturesCompassItem;
import com.chaosthedude.naturescompass.util.CompassState;
import dev.simulated_team.simulated.content.blocks.nav_table.NavTableBlockEntity;
import dev.simulated_team.simulated.content.blocks.nav_table.navigation_target.NavigationTarget;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class NaturesCompassNavigationTarget implements NavigationTarget {
	@Override
	public @Nullable Vec3 getTarget(final NavTableBlockEntity navBE, final ItemStack self) {
		// 1.20.1: the found coordinates live in item NBT behind CompassState (the FOUND_X/FOUND_Z
		// data components the upstream read are 1.20.5+), so the FOUND state is the presence check.
		final NaturesCompassItem compass = NaturesCompass.naturesCompass;
		if (compass.getState(self) == CompassState.FOUND) {
			final Vec3 pos = navBE.getProjectedSelfPos();
			return new Vec3(compass.getFoundBiomeX(self), pos.y(), compass.getFoundBiomeZ(self));
		}

		return null;
	}

	@Override
	public float getMaxRange() {
		return 0;
	}
}

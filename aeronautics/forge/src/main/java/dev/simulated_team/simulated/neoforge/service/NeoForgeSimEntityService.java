package dev.simulated_team.simulated.neoforge.service;

import com.tterrag.registrate.builders.EntityBuilder;
import dev.simulated_team.simulated.index.SimEntityTypes;
import dev.simulated_team.simulated.service.SimEntityService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.util.FakePlayer;

public class NeoForgeSimEntityService implements SimEntityService {

	@Override
	public CompoundTag getCustomData(final Entity player) {
		return player.getPersistentData();
	}

	@Override
	public double getPlayerReach(final Player player) {
		// 1.20.1: Attributes.BLOCK_INTERACTION_RANGE (1.20.5+) -> Forge's BLOCK_REACH attribute
		return player.getAttributeValue(ForgeMod.BLOCK_REACH.get());
	}

	@Override
	public boolean isFake(final Player player) {
		// 1.20.1: NeoForge's Player#isFakePlayer() extension does not exist -> instanceof FakePlayer
		return player instanceof FakePlayer;
	}

	@Override
	public <T extends Entity, P> EntityBuilder<T, P> loaderEntityTransform(final EntityBuilder<T, P> builder, final SimEntityTypes.EntityLoaderData data) {
		return builder.properties(p -> {
			if (data.immuneToFire())
				p.fireImmune();

			p.setTrackingRange(data.clientTrackingRange());
			p.setUpdateInterval(data.updateFrequency());
			p.sized(data.width(), data.height());
			p.setShouldReceiveVelocityUpdates(data.sendVelocity());
		});
	}
}

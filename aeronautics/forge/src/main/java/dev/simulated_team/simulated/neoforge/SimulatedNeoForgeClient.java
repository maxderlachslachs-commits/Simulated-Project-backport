package dev.simulated_team.simulated.neoforge;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.SimulatedClient;
import dev.simulated_team.simulated.neoforge.events.SimNeoForgeClientEvents;
import net.createmod.catnip.config.ui.BaseConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;

/**
 * 1.20.1: Forge has no client-dist {@code @Mod} entry ({@code @Mod(dist = Dist.CLIENT)} is
 * NeoForge-only) — this is now a plain holder invoked from {@link SimulatedNeoForge} behind
 * {@code DistExecutor.unsafeRunWhenOn(Dist.CLIENT, ...)}.
 */
public final class SimulatedNeoForgeClient {

	private SimulatedNeoForgeClient() {
	}

	public static void init(final IEventBus modEventBus, final IEventBus forgeBus) {
		// 1.20.1: NeoForge's IConfigScreenFactory extension point -> Forge's ConfigScreenHandler.ConfigScreenFactory.
		ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
				() -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, screen) -> new BaseConfigScreen(screen, Simulated.MOD_ID)));

		forgeBus.register(SimNeoForgeClientEvents.class);
		modEventBus.register(SimNeoForgeClientEvents.ModBusEvents.class);
		dev.simulated_team.simulated.index.neoforge.SimParticleTypesImpl.registerClientEventListeners(modEventBus);
		SimulatedClient.PLUNGER_LAUNCHER_RENDER_HANDLER.registerListeners(forgeBus);

		SimulatedClient.init();
	}

}

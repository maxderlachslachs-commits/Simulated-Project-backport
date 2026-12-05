package dev.eriksonn.aeronautics.neoforge;

import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.AeronauticsClient;
import dev.eriksonn.aeronautics.neoforge.events.AeroNeoForgeClientEvents;
import net.createmod.catnip.config.ui.BaseConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;

/**
 * 1.20.1: Forge has no client-dist {@code @Mod} entry ({@code @Mod(dist = Dist.CLIENT)} is
 * NeoForge-only) — this is now a plain holder invoked from {@link AeronauticsNeoForge} behind
 * {@code DistExecutor.unsafeRunWhenOn(Dist.CLIENT, ...)}.
 */
public final class AeronauticsNeoForgeClient {

	private AeronauticsNeoForgeClient() {
	}

	public static void init(final IEventBus modBus, final IEventBus forgeBus) {
		forgeBus.register(AeroNeoForgeClientEvents.class);
		modBus.register(AeroNeoForgeClientEvents.ModBusEvents.class);
		dev.eriksonn.aeronautics.neoforge.index.AeroParticleTypesNeoForge.registerClientEventListeners(modBus);

		// 1.20.1: NeoForge's IConfigScreenFactory extension point -> Forge's ConfigScreenHandler.ConfigScreenFactory.
		ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
				() -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, screen) -> new BaseConfigScreen(screen, Aeronautics.MOD_ID)));

		// TODO 1.20.1: ForgeVeilRegisterBlockLayersEvent has no shim equivalent, so the two custom
		// levitite chunk layers cannot exist yet (see AeronauticsClient#registerEvents). Only upstream's
		// SOLID member of the levitite ChunkRenderTypeSet is registered, from
		// AeroNeoForgeClientEvents.ModBusEvents#clientSetup.

		AeronauticsClient.init();
	}
}

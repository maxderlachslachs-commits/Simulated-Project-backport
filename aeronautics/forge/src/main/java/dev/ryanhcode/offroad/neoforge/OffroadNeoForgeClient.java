package dev.ryanhcode.offroad.neoforge;

import dev.ryanhcode.offroad.Offroad;
import dev.ryanhcode.offroad.OffroadClient;
import net.createmod.catnip.config.ui.BaseConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

/**
 * 1.20.1: Forge has no client-dist {@code @Mod} entry ({@code @Mod(dist = Dist.CLIENT)} is
 * NeoForge-only) — this is now a plain holder invoked from {@link OffroadNeoForge} behind
 * {@code DistExecutor.unsafeRunWhenOn(Dist.CLIENT, ...)}.
 */
public final class OffroadNeoForgeClient {

	private OffroadNeoForgeClient() {
	}

	public static void init() {
		// 1.20.1: NeoForge's IConfigScreenFactory extension point -> Forge's ConfigScreenHandler.ConfigScreenFactory.
		ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
				() -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, screen) -> new BaseConfigScreen(screen, Offroad.MOD_ID)));

		OffroadClient.init();
	}
}

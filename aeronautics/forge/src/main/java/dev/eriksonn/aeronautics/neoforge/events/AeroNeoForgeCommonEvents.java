package dev.eriksonn.aeronautics.neoforge.events;

import com.simibubi.create.compat.jei.ConversionRecipe;
import com.simibubi.create.compat.jei.category.MysteriousItemConversionCategory;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder;
import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.data.AeroAdvancementTriggers;
import dev.simulated_team.simulated.service.SimPlatformService;
import dev.eriksonn.aeronautics.events.AeronauticsCommonEvents;
import dev.eriksonn.aeronautics.index.*;
import dev.eriksonn.aeronautics.neoforge.data.recipe.AeroProcessingRecipeGen;
import dev.eriksonn.aeronautics.neoforge.index.AeroFluidsNeoForge;
import dev.eriksonn.aeronautics.neoforge.service.NeoForgeAeroConfigService;
import net.createmod.catnip.config.ConfigBase;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.RegisterEvent;

import java.util.concurrent.CompletableFuture;

/**
 * 1.20.1: NeoForge game/mod bus hooks ported to Forge 1.20.1. Registered explicitly from
 * {@link dev.eriksonn.aeronautics.neoforge.AeronauticsNeoForge} (the NeoForge
 * {@code @EventBusSubscriber} auto-scan annotation is dropped so listeners register exactly once,
 * mirroring the simulated Forge loader's wiring).
 */
public class AeroNeoForgeCommonEvents {

	@SubscribeEvent
	public static void serverStop(final ServerStoppedEvent event) {
		AeronauticsCommonEvents.onServerStopped(event.getServer());
	}

	/**
	 * 1.20.1: replacement for upstream's NeoForge data map
	 * {@code data/neoforge/data_maps/item/furnace_fuels.json}, which gives every item in
	 * {@code #aeronautics:envelope} a burn time of 100. Data maps do not exist on Forge 1.20.1;
	 * {@link FurnaceFuelBurnTimeEvent} is the equivalent hook and is the one Forge itself routes
	 * {@code ForgeHooks#getBurnTime} through, so this covers furnace fuel slots, recipe validity and
	 * the portable engine (which reads the same value) from one place.
	 *
	 * <p>Driven off the tag, not the 32 individual items, so new envelope colours or variants are
	 * picked up automatically. The recipe type is deliberately not filtered: the upstream data map is
	 * not scoped to one either, and the event fires with a null type for generic queries.</p>
	 */
	@SubscribeEvent
	public static void envelopeBurnTime(final FurnaceFuelBurnTimeEvent event) {
		if (event.getItemStack().is(AeroTags.ItemTags.ENVELOPE)) {
			event.setBurnTime(100);
		}
	}

	// 1.20.1: ServerTickEvent.Post -> TickEvent.ServerTickEvent with an END phase check.
	@SubscribeEvent
	public static void postServerTick(final TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}

		final MinecraftServer server = event.getServer();
		for (final ServerLevel level : server.getAllLevels()) {
			AeronauticsCommonEvents.onServerTickEnd(level);
		}
	}

	public static class ModBusEvents {

		@SubscribeEvent
		public static void registerEvent(final RegisterEvent event) {
			AeroArmInteractionPoints.init();
		}

		// 1.20.1: BuiltInRegistries.TRIGGER_TYPES does not exist (criterion triggers are registered
		// through the static CriteriaTriggers map, not a registry) — the advancement registration
		// moved from the RegisterEvent TRIGGER_TYPES branch to common setup. The JEI compat wiring
		// (upstream: same TRIGGER_TYPES branch) moved here with it.
		@SubscribeEvent
		public static void commonSetup(final FMLCommonSetupEvent event) {
			event.enqueueWork(() -> {
				AeroAdvancements.init();
				AeroAdvancementTriggers.register();
				// 1.20.1: FluidInteractionRegistry is not thread-safe — registered on the main thread.
				AeroFluidsNeoForge.registerFluidInteractions();

				if (SimPlatformService.INSTANCE.isLoaded("jei")) {
					jeiCompat();
				}
			});
		}

		// todo: move this somewhere more proper
		private static void jeiCompat() {
			// 1.20.1: FluidEntry#getBucket returns Optional on this Registrate line (upstream .get()
			// was NullableSupplier), and MysteriousItemConversionCategory.RECIPES holds plain
			// ConversionRecipes — no RecipeHolder, the recipe id goes into the builder instead
			// (StandardProcessingRecipe.Builder is Create 1.21; 1.20.1 uses ProcessingRecipeBuilder).
			MysteriousItemConversionCategory.RECIPES.add(
					ConversionRecipe.create(AeroFluidsNeoForge.LEVITITE_BLEND.getBucket().orElseThrow().getDefaultInstance(),
							AeroBlocks.LEVITITE.asItem().getDefaultInstance()));
			MysteriousItemConversionCategory.RECIPES.add(
					ConversionRecipe.create(AeroFluidsNeoForge.LEVITITE_BLEND.getBucket().orElseThrow().getDefaultInstance(),
							AeroBlocks.PEARLESCENT_LEVITITE.asItem().getDefaultInstance()));

			final ResourceLocation recipeId = Aeronautics.path("conversion_music_disc_cloud_skipper");
			final ConversionRecipe recipe = new ProcessingRecipeBuilder<>(ConversionRecipe::new, recipeId)
					.withItemIngredients(Ingredient.of(AeroTags.ItemTags.CONVERTS_TO_CLOUD_SKIPPER))
					.withSingleItemOutput(AeroItems.MUSIC_DISC_CLOUD_SKIPPER.asStack())
					.build();
			MysteriousItemConversionCategory.RECIPES.add(recipe);
		}

		// 1.20.1: GatherDataEvent#getMods() does not exist on Forge — the event already fires once
		// per mod container, so the "contains(MOD_ID)" gate is implicit.
		@SubscribeEvent(priority = EventPriority.HIGH)
		public static void gatherDataHighPriority(final GatherDataEvent event) {
			AeroTags.addGenerators();
		}

		@SubscribeEvent
		public static void gatherData(final GatherDataEvent event) {
			final DataGenerator generator = event.getGenerator();
			final PackOutput output = generator.getPackOutput();
			final CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

			generator.addProvider(event.includeServer(), new AeroAdvancements(output, lookupProvider));
			generator.addProvider(event.includeServer(), AeroProcessingRecipeGen.registerAll(output, lookupProvider));
			// 1.20.1: event.addProvider(...) -> generator.addProvider(run, ...)
			generator.addProvider(event.includeClient(), AeroSoundEvents.REGISTRY.getProvider(output));
		}

		@SubscribeEvent
		public static void loadConfig(final ModConfigEvent.Loading event) {
			for (final ConfigBase config : NeoForgeAeroConfigService.CONFIGS.values()) {
				if (config.specification == event.getConfig().getSpec()) {
					config.onLoad();
				}
			}
		}

		@SubscribeEvent
		public static void reloadConfig(final ModConfigEvent.Reloading event) {
			for (final ConfigBase config : NeoForgeAeroConfigService.CONFIGS.values()) {
				if (config.specification == event.getConfig().getSpec()) {
					config.onReload();
				}
			}
		}
	}
}

package dev.simulated_team.simulated.neoforge.events;


import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.command.SimCommand;
import dev.simulated_team.simulated.content.end_sea.EndSeaPhysicsData;
import dev.simulated_team.simulated.data.advancements.SimAdvancementTriggers;
import dev.simulated_team.simulated.data.advancements.SimAdvancements;
import dev.simulated_team.simulated.data.neoforge.SimProcessingRecipeGen;
import dev.simulated_team.simulated.events.SimulatedCommonClientEvents;
import dev.simulated_team.simulated.events.SimulatedCommonEvents;
import dev.simulated_team.simulated.index.SimArmInteractions;
import dev.simulated_team.simulated.index.SimSoundEvents;
import dev.simulated_team.simulated.index.SimTags;
import dev.simulated_team.simulated.index.neoforge.NeoForgeSimStats;
import dev.simulated_team.simulated.multiloader.energy.SingleBattery;
import dev.simulated_team.simulated.multiloader.energy.SingleBatteryWrapper;
import dev.simulated_team.simulated.multiloader.inventory.AbstractContainer;
import dev.simulated_team.simulated.multiloader.inventory.neoforge.ContainerWrapper;
import dev.simulated_team.simulated.multiloader.tanks.SingleTank;
import dev.simulated_team.simulated.multiloader.tanks.neoforge.SingleTankWrapper;
import dev.simulated_team.simulated.neoforge.service.NeoForgeSimConfigService;
import dev.simulated_team.simulated.neoforge.service.NeoForgeSimInventoryService;
import dev.simulated_team.simulated.util.hold_interaction.HoldInteractionManager;
import foundry.veil.api.network.VeilPacketManager;
import net.createmod.catnip.config.ConfigBase;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.registries.RegisterEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

/**
 * 1.20.1: NeoForge game/mod bus hooks ported to Forge 1.20.1. Registered explicitly from
 * {@link dev.simulated_team.simulated.neoforge.SimulatedNeoForge} (the NeoForge
 * {@code @EventBusSubscriber} auto-scan annotation is dropped so listeners register exactly once,
 * mirroring the sable Forge loader's wiring).
 */
public class SimNeoForgeCommonEvents {

	@SubscribeEvent
	public static void loadChunk(final ChunkEvent.Load event) {
		SimulatedCommonEvents.onChunkLoad(event.getLevel(), event.getChunk(), event.isNewChunk());
	}

	@SubscribeEvent
	public static void playerLoggedIn(final PlayerEvent.PlayerLoggedInEvent event) {
		final Player player = event.getEntity();
		SimulatedCommonEvents.onPlayerLoggedIn(player);
	}

	@SubscribeEvent
	public static void registerCommands(final RegisterCommandsEvent event) {
		SimCommand.register(event.getDispatcher(), event.getBuildContext());
	}

	@SubscribeEvent
	public static void serverStopped(final ServerStoppedEvent event) {
		SimulatedCommonEvents.onServerStopped(event.getServer());
	}

	// 1.20.1: ServerTickEvent.Post -> TickEvent.ServerTickEvent with an END phase check.
	@SubscribeEvent
	public static void postServerTick(final TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}

		final MinecraftServer server = event.getServer();
		for (final ServerLevel level : server.getAllLevels()) {
			SimulatedCommonEvents.onServerTickEnd(level);
		}
	}

	// 1.20.1: NeoForge's OnDatapackSyncEvent#getRelevantPlayers() has no Forge equivalent. Forge
	// exposes getPlayer() (the single joining player, or null for a global sync) and
	// getPlayerList(). Packet dispatch goes through the sable Veil-shim's VeilPacketManager sink
	// (same pattern as SableForge#syncDataPack).
	@SubscribeEvent
	public static void syncDataPack(final OnDatapackSyncEvent event) {
		final ServerPlayer player = event.getPlayer();
		final VeilPacketManager.PacketSink sink = player != null
				? VeilPacketManager.player(player)
				: VeilPacketManager.all(event.getPlayerList().getServer());
		EndSeaPhysicsData.syncDataPacket(sink);
	}

	@SubscribeEvent
	public static void addReloadListeners(final AddReloadListenerEvent event) {
		event.addListener(EndSeaPhysicsData.ReloadListener.INSTANCE);
	}

	/**
	 * 1.20.1: NeoForge's {@code UseItemOnBlockEvent} (UsePhase.ITEM_AFTER_BLOCK) does not exist on
	 * Forge 1.20.1. Approximated with a LOW-priority client-side {@code RightClickBlock} listener so
	 * it runs after the default-priority right-click handlers below (NeoForge fired the item phase
	 * after RightClickBlock). Covers both the merging-glue item handler and the hold-interaction
	 * suppression that lived in {@code useItemOnBlockClient}.
	 */
	@SubscribeEvent(priority = EventPriority.LOW)
	public static void useItemOnBlock(final PlayerInteractEvent.RightClickBlock event) {
		if (event.getLevel().isClientSide()) {
			if (event.getEntity() != null) {
				if (SimulatedCommonClientEvents.useItemOnBlockEvent(event.getLevel(), event.getEntity(), event.getItemStack(), event.getHand())) {
					// 1.20.1: ItemInteractionResult.CONSUME -> InteractionResult.CONSUME
					event.setCancellationResult(InteractionResult.CONSUME);
					event.setCanceled(true);
					return;
				}
			}

			useItemOnBlockClient(event);
		}
	}

	@SubscribeEvent
	public static void rightClickBlock(final PlayerInteractEvent.RightClickBlock event) {
		final InteractionResult result = SimulatedCommonEvents.rightClickBlock(event.getLevel(), event.getPos(), event.getEntity(), event.getItemStack());
		if (result != null) {
			event.setCancellationResult(result);
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onLivingEntityUseItem(final PlayerInteractEvent.RightClickItem event) {
		final LivingEntity entity = event.getEntity();
		if (entity instanceof final Player player && player.isLocalPlayer()) {
			SimulatedCommonClientEvents.useItemOnAirEvent(entity.level(), player, event.getItemStack(), event.getHand());
		}
	}


	private static void useItemOnBlockClient(final PlayerInteractEvent.RightClickBlock event) {
		if (event.getEntity().isLocalPlayer() && HoldInteractionManager.isActive()) {
			event.setCanceled(true);
		}
	}

	/**
	 * 1.20.1: NeoForge's mod-bus {@code RegisterCapabilitiesEvent#registerBlockEntity} does not
	 * exist — Forge attaches capabilities per block-entity instance on the game bus. Bridges the
	 * loader-neutral getter holders registered through
	 * {@link NeoForgeSimInventoryService} onto Forge's ITEM_HANDLER / FLUID_HANDLER / ENERGY caps.
	 */
	@SubscribeEvent
	public static void attachBlockEntityCapabilities(final AttachCapabilitiesEvent<BlockEntity> event) {
		final BlockEntity be = event.getObject();

		NeoForgeSimInventoryService.InventoryGetterHolder<? extends BlockEntity> inventory = null;
		for (final NeoForgeSimInventoryService.InventoryGetterHolder<? extends BlockEntity> getter : NeoForgeSimInventoryService.inventoryGetters) {
			if (getter.type() == be.getType()) {
				inventory = getter;
				break;
			}
		}

		NeoForgeSimInventoryService.TankGetterHolder<? extends BlockEntity> tank = null;
		for (final NeoForgeSimInventoryService.TankGetterHolder<? extends BlockEntity> getter : NeoForgeSimInventoryService.fluidTankGetters) {
			if (getter.type() == be.getType()) {
				tank = getter;
				break;
			}
		}

		NeoForgeSimInventoryService.EnergyGetterHolder<? extends BlockEntity> energy = null;
		for (final NeoForgeSimInventoryService.EnergyGetterHolder<? extends BlockEntity> getter : NeoForgeSimInventoryService.energyGetters) {
			if (getter.type() == be.getType()) {
				energy = getter;
				break;
			}
		}

		if (inventory == null && tank == null && energy == null) {
			return;
		}

		final SimCapabilityProvider provider = new SimCapabilityProvider(be, inventory, tank, energy);
		event.addCapability(Simulated.path("multiloader_capabilities"), provider);
		event.addListener(provider::invalidateAll);
	}

	/**
	 * Per-BE Forge capability provider bridging the multiloader containers. LazyOptionals are cached
	 * per capability kind and side (the underlying container for a given (BE, side) is stable) and
	 * invalidated when the BE's capabilities are invalidated.
	 */
	private static final class SimCapabilityProvider implements ICapabilityProvider {

		private static final int SIDES = 7; // 6 directions + null

		private final BlockEntity be;
		@Nullable
		private final NeoForgeSimInventoryService.InventoryGetterHolder<? extends BlockEntity> inventoryGetter;
		@Nullable
		private final NeoForgeSimInventoryService.TankGetterHolder<? extends BlockEntity> tankGetter;
		@Nullable
		private final NeoForgeSimInventoryService.EnergyGetterHolder<? extends BlockEntity> energyGetter;

		private final LazyOptional<?>[] items = new LazyOptional<?>[SIDES];
		private final LazyOptional<?>[] fluids = new LazyOptional<?>[SIDES];
		private final LazyOptional<?>[] energies = new LazyOptional<?>[SIDES];

		private SimCapabilityProvider(final BlockEntity be,
									  @Nullable final NeoForgeSimInventoryService.InventoryGetterHolder<? extends BlockEntity> inventoryGetter,
									  @Nullable final NeoForgeSimInventoryService.TankGetterHolder<? extends BlockEntity> tankGetter,
									  @Nullable final NeoForgeSimInventoryService.EnergyGetterHolder<? extends BlockEntity> energyGetter) {
			this.be = be;
			this.inventoryGetter = inventoryGetter;
			this.tankGetter = tankGetter;
			this.energyGetter = energyGetter;
		}

		private static int sideIndex(@Nullable final Direction side) {
			return side == null ? SIDES - 1 : side.get3DDataValue();
		}

		@Override
		public @NotNull <T> LazyOptional<T> getCapability(final @NotNull Capability<T> cap, @Nullable final Direction side) {
			final int index = sideIndex(side);

			if (cap == ForgeCapabilities.ITEM_HANDLER && this.inventoryGetter != null) {
				if (this.items[index] == null) {
					final AbstractContainer container = this.inventoryGetter.castBlockEntityAndGetInv(this.be, side);
					this.items[index] = container == null ? LazyOptional.empty() : LazyOptional.of(() -> new ContainerWrapper<>(container));
				}
				return this.items[index].cast();
			}

			if (cap == ForgeCapabilities.FLUID_HANDLER && this.tankGetter != null) {
				if (this.fluids[index] == null) {
					final SingleTank container = this.tankGetter.castBlockEntityAndGetInv(this.be, side);
					this.fluids[index] = container == null ? LazyOptional.empty() : LazyOptional.of(() -> new SingleTankWrapper(container));
				}
				return this.fluids[index].cast();
			}

			if (cap == ForgeCapabilities.ENERGY && this.energyGetter != null) {
				if (this.energies[index] == null) {
					final SingleBattery battery = this.energyGetter.castBlockEntityAndGetInv(this.be, side);
					this.energies[index] = battery == null ? LazyOptional.empty() : LazyOptional.of(() -> new SingleBatteryWrapper(battery));
				}
				return this.energies[index].cast();
			}

			return LazyOptional.empty();
		}

		private void invalidateAll() {
			for (final LazyOptional<?>[] cache : new LazyOptional<?>[][]{this.items, this.fluids, this.energies}) {
				for (int i = 0; i < cache.length; i++) {
					if (cache[i] != null) {
						cache[i].invalidate();
						cache[i] = null;
					}
				}
			}
		}
	}

	/**
	 * Mod-event-bus listeners, registered from the entry class.
	 */
	public static class ModBusEvents {

		// 1.20.1: ModifyDefaultComponentsEvent has no equivalent (data components do not exist before
		// 1.20.5) — SimulatedCommonEvents.modifyDefaultComponents is not wired on Forge 1.20.1.

		@SubscribeEvent
		public static void register(final RegisterEvent event) {
			SimArmInteractions.init();
		}

		// 1.20.1: BuiltInRegistries.TRIGGER_TYPES does not exist (criterion triggers are registered
		// through the static CriteriaTriggers map, not a registry) — the advancement registration
		// moved from the RegisterEvent TRIGGER_TYPES branch to common setup.
		@SubscribeEvent
		public static void commonSetup(final FMLCommonSetupEvent event) {
			event.enqueueWork(() -> {
				SimAdvancements.register();
				SimAdvancementTriggers.register();
			});
		}

		// 1.20.1: GatherDataEvent#getMods() does not exist on Forge — the event already fires once
		// per mod container, so the "contains(MOD_ID)" gate is implicit.
		@SubscribeEvent(priority = EventPriority.HIGHEST)
		public static void gatherDataHighPriority(final GatherDataEvent event) {
			SimTags.addGenerators();
		}

		@SubscribeEvent
		public static void gatherData(final GatherDataEvent event) {
			final DataGenerator generator = event.getGenerator();

			final PackOutput output = generator.getPackOutput();
			final CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

			// 1.20.1: event.addProvider(...) -> generator.addProvider(run, ...)
			generator.addProvider(event.includeClient(), SimSoundEvents.REGISTRY.getProvider(output));

			generator.addProvider(event.includeServer(), new SimAdvancements(output, lookupProvider));
			generator.addProvider(event.includeServer(), SimProcessingRecipeGen.registerAll(output, lookupProvider));
		}

		@SubscribeEvent
		public static void loadConfig(final ModConfigEvent.Loading event) {
			for (final ConfigBase config : NeoForgeSimConfigService.CONFIGS.values()) {
				if (config.specification == event.getConfig().getSpec()) {
					config.onLoad();
				}
			}

		}

		@SubscribeEvent
		public static void reloadConfig(final ModConfigEvent.Reloading event) {
			for (final ConfigBase config : NeoForgeSimConfigService.CONFIGS.values()) {
				if (config.specification == event.getConfig().getSpec()) {
					config.onReload();
				}
			}

		}

		@SubscribeEvent
		public static void postRegister(final FMLLoadCompleteEvent event) {
			NeoForgeSimStats.bootstrap();
		}
	}

}

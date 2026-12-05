package dev.simulated_team.simulated.neoforge.events;

import dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterItemBindHandler;
import dev.simulated_team.simulated.content.entities.diagram.screen.DiagramOutlineShader;
import dev.simulated_team.simulated.client.SubLevelHitOutlineRenderer;
import dev.simulated_team.simulated.events.SimulatedCommonClientEvents;
import dev.simulated_team.simulated.index.SimClickInteractions;
import dev.simulated_team.simulated.index.SimItems;
import dev.simulated_team.simulated.index.SimKeys;
import dev.simulated_team.simulated.neoforge.service.SimpleResourceManagerRegistryService;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * 1.20.1: NeoForge client hooks ported to Forge 1.20.1. Client-only — registered from
 * {@link dev.simulated_team.simulated.neoforge.SimulatedNeoForgeClient} behind a
 * {@code DistExecutor} client gate (the NeoForge {@code @EventBusSubscriber(Dist.CLIENT)}
 * auto-scan annotation is dropped so listeners register exactly once).
 */
public class SimNeoForgeClientEvents {

	// 1.20.1: ClientTickEvent.Pre/Post -> TickEvent.ClientTickEvent with phase checks.
	@SubscribeEvent
	public static void clientTick(final TickEvent.ClientTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			SimulatedCommonClientEvents.preClientTick(Minecraft.getInstance());
		} else {
			SimulatedCommonClientEvents.postClientTick(Minecraft.getInstance());
		}
	}

	@SubscribeEvent
	public static void postRenderGui(final RenderGuiEvent.Post event) {
		// 1.20.1: DeltaTracker#getGameTimeDeltaPartialTick(false) -> plain float partial tick.
		SimulatedCommonClientEvents.renderOverlays(event.getGuiGraphics(), event.getPartialTick());
	}

	@SubscribeEvent
	public static void keyInput(final InputEvent.Key event) {
		SimulatedCommonClientEvents.onAfterKeyPress(event.getKey(), event.getScanCode(), event.getAction(), event.getModifiers());
	}

	@SubscribeEvent
	public static void postMouseButtonInput(final InputEvent.MouseButton.Post event) {
		SimulatedCommonClientEvents.onAfterMouseInput(event.getButton(), event.getModifiers(), event.getAction());
	}

	// 1.20.1: FIX - moved here from SimNeoForgeCommonEvents, which registered it on the FORGE bus
	// (both dists) from the common @Mod constructor. InputEvent.InteractionKeyMappingTriggered is a
	// client-only event class; forgeBus.register(SimNeoForgeCommonEvents.class) has to resolve every
	// @SubscribeEvent method's parameter type to build the listener list, which crashed every
	// dedicated server with "Attempted to load class .../KeyMapping for invalid dist
	// DEDICATED_SERVER" before a single mod finished constructing.
	@SubscribeEvent
	public static void interactionKeyMappingTriggered(final InputEvent.InteractionKeyMappingTriggered event) {
		if (event.isUseItem()) {
			if (SimulatedCommonClientEvents.useItemMappingTriggered()) {
				event.setCanceled(true);
				event.setSwingHand(false);
			}
		}
	}

	@SubscribeEvent
	public static void playerInteractRightClickBlock(final PlayerInteractEvent.RightClickBlock event) {
		if (event.getEntity().isLocalPlayer()) {
			final InteractionResult res = SimulatedCommonClientEvents.onRightClickBlock(event.getEntity(), event.getHand(), event.getPos(), event.getHitVec());

			if (res != null) {
				event.setCancellationResult(res);
				event.setCanceled(true);
				return;
			}
		}

		// 1.20.1: ItemStack#is(Holder<Item>) does not exist / registrate's ItemEntry is not a Holder -> unwrap with get()
		if (event.getItemStack().is(SimItems.HONEY_GLUE.get())) {
			// 1.20.1: TriState.FALSE -> Event.Result.DENY
			event.setUseBlock(Event.Result.DENY);
			if (event.getLevel().isClientSide) {
				SimClickInteractions.HONEY_GLUE_MANAGER.selectPos(event.getPos(), event.getEntity(), event.getItemStack());
			}
			event.setCancellationResult(InteractionResult.SUCCESS);
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void itemTooltip(final ItemTooltipEvent event) {
		SimulatedCommonClientEvents.appendTooltip(event.getItemStack(), event.getFlags(), event.getEntity(), event.getToolTip());
	}

	// 1.20.1: the sole outline path for sub-level blocks (restored 2026-08-18). The sable-side
	// block_outline_render.LevelRendererMixin rewrite this comment used to defer to was deleted on
	// 2026-08-17 after eleven failed attempts, which left NO outline at all. See the class javadoc of
	// SubLevelHitOutlineRenderer for why this version follows rotated ships where the July AABB one
	// could not. Cancels vanilla, which would draw the box at raw plot coordinates (~2.05e7).
	@SubscribeEvent
	public static void renderSubLevelHighlight(final RenderHighlightEvent.Block event) {
		if (SubLevelHitOutlineRenderer.render(event)) {
			event.setCanceled(true);
		}
	}

	public static class ModBusEvents {

		@SubscribeEvent
		public static void registerKeyMappings(final RegisterKeyMappingsEvent event) {
			SimKeys.registerTo(event::register);
		}

		// 1.20.1: RegisterGuiLayersEvent/LayeredDraw.Layer -> RegisterGuiOverlaysEvent/IGuiOverlay
		// (Forge namespaces the overlay id with the active mod container, so only the path is passed).
		@SubscribeEvent
		public static void registerGuiLayers(final RegisterGuiOverlaysEvent event) {
			event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "linked_typewriter_binding",
					(gui, guiGraphics, partialTick, width, height) -> LinkedTypewriterItemBindHandler.renderOverlay(guiGraphics, partialTick));
		}

		@SubscribeEvent
		public static void addReloadListener(final RegisterClientReloadListenersEvent event) {
			for (final PreparableReloadListener listener : SimpleResourceManagerRegistryService.LISTENERS) {
				event.registerReloadListener(listener);
			}
		}

		// 1.20.1: the contraption diagram's Veil post pipeline (pinwheel/post/diagram.json) has no
		// backend on the shimmed Veil; its outline/dither pass is ported to a plain core shader
		// (assets/simulated/shaders/core/diagram/outline_diagram) registered here, same scheme as
		// sable's dynamic-shade chunk shaders.
		@SubscribeEvent
		public static void registerShaders(final RegisterShadersEvent event) {
			DiagramOutlineShader.register(event);
			dev.simulated_team.simulated.index.client.SimCoreShaders.register(event);
		}
	}
}

package dev.ryanhcode.sable.forge;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.SableCommonEvents;
import dev.ryanhcode.sable.command.SableCommand;
import dev.ryanhcode.sable.command.argument.SubLevelSelectorModifiers;
import dev.ryanhcode.sable.index.SableAttributes;
import dev.ryanhcode.sable.physics.config.FloatingBlockMaterialDataHandler;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertiesDefinitionLoader;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import foundry.veil.api.network.VeilPacketManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Forge 1.20.1 entrypoint for Sable. Backport of {@code dev.ryanhcode.sable.neoforge.SableNeoForge}.
 *
 * <p>Wires Sable's common init into Forge's mod- and game-event buses:
 * common init, command registration, datapack reload listeners, attribute registration
 * and datapack-sync packet dispatch.</p>
 */
@Mod(Sable.MOD_ID)
public final class SableForge {

    private static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES, Sable.MOD_ID);

    // NeoForge: DeferredRegister.create(BuiltInRegistries.ATTRIBUTE, MOD_ID) and the holders were
    // assigned to SableAttributes directly. Forge 1.20.1's DeferredRegister#register returns a
    // RegistryObject (not an Attribute), so the resolved Attribute is published into the common
    // SableAttributes fields once registration is complete (serverSetup / FMLCommonSetupEvent).
    private static final RegistryObject<Attribute> PUNCH_STRENGTH =
            ATTRIBUTES.register(SableAttributes.PUNCH_STRENGTH_NAME, () -> SableAttributes.PUNCH_STRENGTH_ATTRIBUTE);
    private static final RegistryObject<Attribute> PUNCH_COOLDOWN =
            ATTRIBUTES.register(SableAttributes.PUNCH_COOLDOWN_NAME, () -> SableAttributes.PUNCH_COOLDOWN_ATTRIBUTE);

    public SableForge() {
        Sable.init();

        final IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        final IEventBus forgeBus = MinecraftForge.EVENT_BUS;

        forgeBus.addListener(this::registerCommand);
        forgeBus.addListener(this::registerReloadListeners);
        modBus.addListener(this::serverSetup);
        modBus.addListener(this::onModifyAttributes);
        forgeBus.addListener(this::syncDataPack);

        SubLevelSelectorModifiers.registerModifiers();

        // S0 client tick driver: ticks the per-ClientLevel ClientSubLevelContainer so sub-level pose
        // interpolation advances. Gated to Dist.CLIENT via DistExecutor so the client-only
        // SableForgeClientEvents class is never linked on a dedicated server.
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SableForgeClientEvents.register(forgeBus));

        // Client-only mod-bus hooks (dynamic directional shading core shaders via RegisterShadersEvent, which
        // fires on the mod bus). Gated to Dist.CLIENT so client render types are never linked on a server.
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SableForgeClientEvents.registerModBus(modBus));

        ATTRIBUTES.register(modBus);

        // CONFIG: SableConfig.SPEC removed in the backport (SableConfig is now a plain holder class).
        // modContainer.registerConfig(...) intentionally skipped.

        // CrashReportCallables.registerHeader(...) has no Forge 1.20.1 equivalent — skipped.
        // TODO Phase2: surface Sable.getCrashHeader() via a Forge crash-report mechanism if one becomes available.
    }

    private void registerReloadListeners(final AddReloadListenerEvent event) {
        event.addListener(PhysicsBlockPropertiesDefinitionLoader.INSTANCE);
        event.addListener(DimensionPhysicsData.ReloadListener.INSTANCE);
        event.addListener(FloatingBlockMaterialDataHandler.ReloadListener.INSTANCE);
    }

    private void serverSetup(final FMLCommonSetupEvent event) {
        // Publish the registered attributes into the loader-neutral SableAttributes holder.
        SableAttributes.PUNCH_STRENGTH = PUNCH_STRENGTH.get();
        SableAttributes.PUNCH_COOLDOWN = PUNCH_COOLDOWN.get();
        SableAttributes.register();
    }

    /**
     * Backport fix (paddling crash). The common {@link SableAttributes#register()} hack mutates the vanilla
     * {@code DefaultAttributes} PLAYER supplier, which is unreliable on Forge 1.20.1 (Forge builds player
     * attributes through its own event-driven supplier). If the punch attributes never land on the player,
     * {@code ServerboundPunchSubLevelPacket.handle} NPEs on {@code player.getAttribute(PUNCH_STRENGTH)} in the
     * server tick loop and crashes the world — reproduced by paddling water with a shovel. This is the canonical
     * Forge path to add attributes to an existing entity type; the two mechanisms are idempotent (the supplier
     * is a Map, so a double-add dedupes).
     */
    private void onModifyAttributes(final EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, PUNCH_STRENGTH.get());
        event.add(EntityType.PLAYER, PUNCH_COOLDOWN.get());
    }

    private void registerCommand(final RegisterCommandsEvent event) {
        SableCommand.register(event.getDispatcher(), event.getBuildContext());
    }

    private void syncDataPack(final OnDatapackSyncEvent event) {
        // NeoForge's OnDatapackSyncEvent#getRelevantPlayers() has no Forge equivalent.
        // Forge exposes getPlayer() (the single joining player, or null for a global sync)
        // and getPlayerList() (all online players).
        final ServerPlayer player = event.getPlayer();
        final VeilPacketManager.PacketSink sink = player != null
                ? VeilPacketManager.player(player)
                : VeilPacketManager.all(event.getPlayerList().getServer());
        SableCommonEvents.syncDataPacket(sink);
    }
}

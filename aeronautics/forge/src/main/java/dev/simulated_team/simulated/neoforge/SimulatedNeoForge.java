package dev.simulated_team.simulated.neoforge;

import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.index.SimBlocks;
import dev.simulated_team.simulated.index.neoforge.NeoForgeSimStats;
import dev.simulated_team.simulated.index.neoforge.SimNeoForgeRecipeTypes;
import dev.simulated_team.simulated.index.neoforge.SimParticleTypesImpl;
import dev.simulated_team.simulated.neoforge.events.SimNeoForgeCommonEvents;
import dev.simulated_team.simulated.neoforge.service.NeoForgeSimConfigService;
import dev.simulated_team.simulated.neoforge.service.NeoForgeSimEntityDataSerialization;
import dev.simulated_team.simulated.neoforge.service.compat.NeoForgeSimPeripheralService;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;

/**
 * Forge 1.20.1 entrypoint for the Aeronautics "simulated" mod. Backport of the NeoForge
 * dual-entry ({@code SimulatedNeoForge} + client-dist {@code SimulatedNeoForgeClient}) layout:
 * Forge 1.20.1 allows only one {@code @Mod} class per mod id, so the client entry is invoked from
 * here behind a {@code DistExecutor} gate (same idiom as the sable backport's {@code SableForge}).
 */
@Mod(Simulated.MOD_ID)
public final class SimulatedNeoForge {
    public static final CreativeModeTab TAB = CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + Simulated.MOD_ID + ".group"))
            .icon(() -> new ItemStack(SimBlocks.PHYSICS_ASSEMBLER.get()))
            .build();

    public SimulatedNeoForge() {
        // 1.20.1: NeoForge passed (IEventBus modEventBus, ModContainer modContainer) into the ctor;
        // Forge exposes them through FMLJavaModLoadingContext / ModLoadingContext.
        final IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        final IEventBus forgeBus = MinecraftForge.EVENT_BUS;

        // deferred register tab
        // 1.20.1: DeferredRegister.create(BuiltInRegistries.CREATIVE_MODE_TAB, ...) -> ResourceKey overload
        final DeferredRegister<CreativeModeTab> tabRegister = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Simulated.MOD_ID);
        tabRegister.register("main_tab", () -> TAB);
        tabRegister.register(modEventBus);

        forgeBus.register(SimNeoForgeCommonEvents.class);
        modEventBus.register(SimNeoForgeCommonEvents.ModBusEvents.class);

        SimParticleTypesImpl.register(modEventBus);
        SimNeoForgeRecipeTypes.register(modEventBus);

        NeoForgeSimEntityDataSerialization.register(modEventBus);
        Simulated.getRegistrate().registerEventListeners(modEventBus);

        NeoForgeSimStats.register(modEventBus);

        // 1.20.1: upstream registered NeoForgeSimPeripheralService on the mod bus for
        // RegisterCapabilitiesEvent; the Forge 1.20.1 port hooks ForgeComputerCraftAPI's peripheral
        // provider + AttachCapabilitiesEvent (forge bus) from init() instead. The isLoaded gate keeps
        // CC classes unlinked when the optional mod is absent, exactly as upstream.
        if (ModList.get().isLoaded("computercraft")) {
            NeoForgeSimPeripheralService.init();
        }

        Simulated.init();
        NeoForgeSimConfigService.register(ModLoadingContext.get());

        // Client-only wiring; DistExecutor keeps client classes unlinked on the dedicated server.
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SimulatedNeoForgeClient.init(modEventBus, forgeBus));
    }
}

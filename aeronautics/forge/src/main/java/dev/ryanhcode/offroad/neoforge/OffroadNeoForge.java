package dev.ryanhcode.offroad.neoforge;


import dev.ryanhcode.offroad.Offroad;
import dev.ryanhcode.offroad.events.OffroadCommonEvents;
import dev.ryanhcode.offroad.neoforge.data.OffroadDatagen;
import dev.ryanhcode.offroad.neoforge.service.NeoForgeOffroadConfigService;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * 1.20.1: NeoForge passed (IEventBus modBus, ModContainer modContainer) into the ctor; Forge
 * exposes them through FMLJavaModLoadingContext / ModLoadingContext. The NeoForge client-dist
 * entry ({@code @Mod(dist = Dist.CLIENT)}) does not exist on Forge — the client entry is invoked
 * from here behind a {@code DistExecutor} gate (same idiom as {@code SimulatedNeoForge}).
 */
@Mod(Offroad.MOD_ID)
public class OffroadNeoForge {
    public OffroadNeoForge() {
        final IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        final IEventBus forgeBus = MinecraftForge.EVENT_BUS;

        this.modBusRegistry(modBus, forgeBus);

        Offroad.init();

        // 1.20.1: NeoForge ModContainer#registerConfig -> ModLoadingContext#registerConfig
        NeoForgeOffroadConfigService.register(ModLoadingContext.get());

        // Client-only wiring; DistExecutor keeps client classes unlinked on the dedicated server.
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> OffroadNeoForgeClient::init);
    }

    private void modBusRegistry(final IEventBus modBus, final IEventBus forgeBus) {
        // 1.20.1: the config service's ModConfigEvent listeners register explicitly (the NeoForge
        // @EventBusSubscriber auto-scan annotation is dropped).
        modBus.register(NeoForgeOffroadConfigService.class);

        modBus.addListener(OffroadNeoForge::init);
        modBus.addListener(EventPriority.HIGHEST, OffroadDatagen::gatherDataHighPriority);
        modBus.addListener(EventPriority.LOWEST, OffroadDatagen::gatherData);
        modBus.addListener(OffroadDatagen::registerEvent);

        // 1.20.1: LevelTickEvent.Post -> TickEvent.LevelTickEvent with an END phase check.
        forgeBus.addListener((final TickEvent.LevelTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                OffroadCommonEvents.tickLevelEvent(event.level);
            }
        });

        // 1.20.1: GatherDataEvent#getMods() does not exist on Forge — the event already fires once
        // per mod container, so the "contains(MOD_ID)" gate is implicit (handled in OffroadDatagen).

        Offroad.getRegistrate().registerEventListeners(modBus);
    }

    private static void init(final FMLCommonSetupEvent event) {
        // 1.20.1: BuiltInRegistries.TRIGGER_TYPES does not exist (criterion triggers are registered
        // through the static CriteriaTriggers map) — the advancement registration moved from the
        // RegisterEvent TRIGGER_TYPES branch to common setup (see OffroadDatagen).
        event.enqueueWork(OffroadDatagen::registerAdvancements);

        // 1.20.1: ModifyDefaultComponentsEvent has no equivalent (data components do not exist
        // before 1.20.5) — the Create-wheel tire defaults register into the NBT shim once the
        // item registry has settled.
        event.enqueueWork(OffroadCommonEvents::registerDefaultComponents);
    }
}

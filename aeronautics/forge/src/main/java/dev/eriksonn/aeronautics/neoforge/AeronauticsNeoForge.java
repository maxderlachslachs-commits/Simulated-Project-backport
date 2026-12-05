package dev.eriksonn.aeronautics.neoforge;


import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.neoforge.events.AeroNeoForgeCommonEvents;
import dev.eriksonn.aeronautics.neoforge.index.AeroFluidsNeoForge;
import dev.eriksonn.aeronautics.neoforge.index.AeroParticleTypesNeoForge;
import dev.eriksonn.aeronautics.neoforge.service.NeoForgeAeroConfigService;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * 1.20.1: NeoForge passed (IEventBus modBus, ModContainer modContainer) into the ctor; Forge
 * exposes them through FMLJavaModLoadingContext / ModLoadingContext. The NeoForge client-dist
 * entry ({@code @Mod(dist = Dist.CLIENT)}) does not exist on Forge — the client entry is invoked
 * from here behind a {@code DistExecutor} gate (same idiom as {@code SimulatedNeoForge}).
 */
@Mod(Aeronautics.MOD_ID)
public class AeronauticsNeoForge {
    public AeronauticsNeoForge() {
        final IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        final IEventBus forgeBus = MinecraftForge.EVENT_BUS;

        forgeBus.register(AeroNeoForgeCommonEvents.class);
        modBus.register(AeroNeoForgeCommonEvents.ModBusEvents.class);

        AeroParticleTypesNeoForge.registerEventListeners(modBus);
        Aeronautics.getRegistrate().registerEventListeners(modBus);

        Aeronautics.init();
        AeroFluidsNeoForge.init();

        // 1.20.1: NeoForge ModContainer#registerConfig -> ModLoadingContext#registerConfig
        NeoForgeAeroConfigService.register(ModLoadingContext.get());

        // Client-only wiring; DistExecutor keeps client classes unlinked on the dedicated server.
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AeronauticsNeoForgeClient.init(modBus, forgeBus));
    }
}

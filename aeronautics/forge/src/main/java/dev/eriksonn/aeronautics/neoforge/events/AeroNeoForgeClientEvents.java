package dev.eriksonn.aeronautics.neoforge.events;

import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.events.AeronauticsClientEvents;
import dev.eriksonn.aeronautics.index.AeroBlocks;
import dev.eriksonn.aeronautics.index.client.AeroCoreShaders;
import dev.eriksonn.aeronautics.index.client.AeroRenderTypes;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
// 1.20.1: forge class of the same shape (neoforge inherited it unchanged).
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;


/**
 * 1.20.1: NeoForge client hooks ported to Forge 1.20.1. Registered explicitly from
 * {@link dev.eriksonn.aeronautics.neoforge.AeronauticsNeoForgeClient} (the NeoForge
 * {@code @EventBusSubscriber} auto-scan annotation is dropped so listeners register exactly once).
 */
public class AeroNeoForgeClientEvents {

    // 1.20.1: ClientTickEvent.Pre/Post -> TickEvent.ClientTickEvent with phase checks.
    @SubscribeEvent
    public static void clientTick(final TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            AeronauticsClientEvents.clientLevelTick(false);
        } else {
            AeronauticsClientEvents.clientLevelTick(true);
        }
    }


    public static class ModBusEvents {

        // 1.20.1: NeoForge's RegisterClientExtensionsEvent does not exist on Forge — the fluid
        // client extensions are supplied through AeroFluidType#initializeClient instead.

        @SubscribeEvent
        public static void clientSetup(final FMLClientSetupEvent event) {
            // Upstream (aeronautics/neoforge/.../events/AeroNeoForgeClientEvents.java:50-52) registers
            //   ChunkRenderTypeSet.of(RenderType.SOLID, AeroRenderTypes.levitite(), AeroRenderTypes.levititeGhosts())
            // 1.20.1: only the SOLID member is expressible. Forge 1.20.1's RenderType.CHUNK_BUFFER_LAYERS is a
            // static-final ImmutableList of exactly (solid, cutoutMipped, cutout, translucent, tripwire) and
            // RenderType#chunkLayerId is only ever assigned in that class' static initialiser, so a mod-made
            // RenderType keeps chunkLayerId == -1 and ChunkRenderTypeSet.of() fails its
            // Preconditions.checkArgument. Passing the two levitite layers here would throw at client setup.
            // The SOLID member is the base opaque pass and is ported exactly; the two custom layers stay
            // deferred with the rest of the Veil chunk-layer backend.
            final ChunkRenderTypeSet set = ChunkRenderTypeSet.of(RenderType.solid());
            ItemBlockRenderTypes.setRenderLayer(AeroBlocks.LEVITITE.get(), set);
            ItemBlockRenderTypes.setRenderLayer(AeroBlocks.PEARLESCENT_LEVITITE.get(), set);

            // Upstream calls fixChunkRenderTypeSet() here. It is NOT ported: it re-syncs
            // ChunkRenderTypeSet's static CHUNK_RENDER_TYPES_LIST / CHUNK_RENDER_TYPES / all().bits with a
            // chunkBufferLayers() list that Veil has GROWN. On Forge 1.20.1 that list can never grow (see
            // above), so the method would write back byte-identical values - a strict no-op.

            // 1.20.1: moved out of AeronauticsClient.init (mod construction). The shim's custom
            // registries realise suppliers SYNCHRONOUSLY, and the music entries call asHolder() on
            // sound-event RegistryObjects — on Forge those holders only exist after RegisterEvent,
            // so the clinit must wait for setup ("No holder for aeronautics:music.clear" otherwise).
            event.enqueueWork(dev.eriksonn.aeronautics.index.client.AeroSituationalMusic::init);
        }

        // 1.20.1: the Veil (pinwheel) shader programs have no backend on the shimmed Veil; their
        // core-shader ports (assets/aeronautics/shaders/core/...) register here — same scheme as
        // simulated's DiagramOutlineShader in SimNeoForgeClientEvents.ModBusEvents.
        @SubscribeEvent
        public static void registerShaders(final RegisterShadersEvent event) {
            AeroCoreShaders.register(event);
        }

        @SubscribeEvent
        public static void registerRegisterStageEvent(final RenderLevelStageEvent.RegisterStageEvent event) {
            event.register(Aeronautics.path("levitite"), AeroRenderTypes.levitite());
            event.register(Aeronautics.path("levitite_ghosts"), AeroRenderTypes.levititeGhosts());
        }
    }
}

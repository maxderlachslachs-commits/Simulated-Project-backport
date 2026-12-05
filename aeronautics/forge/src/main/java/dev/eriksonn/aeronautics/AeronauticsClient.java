package dev.eriksonn.aeronautics;

import dev.eriksonn.aeronautics.content.blocks.hot_air.balloon.effect.ClientBalloonEffectRenderer;
import dev.eriksonn.aeronautics.content.blocks.levitite.LevititeShaderManager;
import dev.eriksonn.aeronautics.content.ponder.AeroPonderPlugin;
import dev.eriksonn.aeronautics.index.AeroClickInteractions;
import dev.eriksonn.aeronautics.index.AeroPartialModels;
import dev.eriksonn.aeronautics.index.client.AeroClientRegistries;
import dev.eriksonn.aeronautics.index.client.AeroRenderTypes;
import dev.eriksonn.aeronautics.index.client.AeroSituationalMusic;
import foundry.veil.api.event.VeilRenderLevelStageEvent;
import foundry.veil.platform.VeilEventPlatform;
import net.createmod.ponder.foundation.PonderIndex;

public class AeronauticsClient {
    public static void init() {
        PonderIndex.addPlugin(new AeroPonderPlugin());

        AeroClientRegistries.init();
        AeroPartialModels.init();
        // 1.20.1: AeroSituationalMusic.init() moved to FMLClientSetupEvent (AeroNeoForgeClientEvents.
        // ModBusEvents#clientSetup) — its entries need registered sound-event holders, which Forge
        // only provides after RegisterEvent (mod construction is too early).
        AeroClickInteractions.init();

        registerEvents();
    }

    private static void registerEvents() {
        VeilEventPlatform.INSTANCE.onVeilRenderLevelStage((stage,
                                                           levelRenderer,
                                                           bufferSource,
                                                           matrixStack,
                                                           frustumMatrix,
                                                           projectionMatrix,
                                                           renderTick,
                                                           deltaTracker,
                                                           camera,
                                                           frustum) -> {
            // 1.20.1: per-frame world-mode uniform feed for the levitite core shader (upstream did
            // this from LevelRendererMixin per levitite chunk-layer draw; the shim has no custom
            // chunk layers, so feed once at the earliest stage of the frame instead). No-op while
            // the shader is unavailable.
            if (stage == VeilRenderLevelStageEvent.Stage.AFTER_SKY) {
                LevititeShaderManager.feedCoreShader(camera, deltaTracker);
            }

            ClientBalloonEffectRenderer.onRenderLevelStage(stage, frustumMatrix, projectionMatrix, renderTick);
        });

        // TODO 1.20.1 Veil-render deferred: onVeilRegisterBlockLayers does not exist on the shim
        // (custom chunk-layer block rendering needs the Veil render pipeline). Levitite blocks fall
        // back to vanilla render types until the Veil backend is ported.
        // VeilEventPlatform.INSTANCE.onVeilRegisterBlockLayers(registry -> {
        //     registry.registerBlockLayer(AeroRenderTypes.levitite());
        //     registry.registerBlockLayer(AeroRenderTypes.levititeGhosts());
        // });

        VeilEventPlatform.INSTANCE.onVeilRegisterFixedBuffers(registry -> {
            registry.registerFixedBuffer(VeilRenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES, AeroRenderTypes.levitite());
            registry.registerFixedBuffer(VeilRenderLevelStageEvent.Stage.AFTER_WEATHER, AeroRenderTypes.levititeGhosts());
        });
    }
}

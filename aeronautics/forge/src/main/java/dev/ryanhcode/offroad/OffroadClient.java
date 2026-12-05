package dev.ryanhcode.offroad;

import dev.ryanhcode.offroad.content.ponder.OffroadPonderPlugin;
import dev.ryanhcode.offroad.index.OffroadPartialModels;
import dev.ryanhcode.offroad.index.client.OffroadRenderTypes;
import foundry.veil.api.event.VeilRenderLevelStageEvent;
import foundry.veil.platform.VeilEventPlatform;
import net.createmod.ponder.foundation.PonderIndex;

public class OffroadClient {
	public static void init() {
		PonderIndex.addPlugin(new OffroadPonderPlugin());

		OffroadPartialModels.init();

		// 1.20.1: give the Wheel Mount's mechanical parts (telescope/spring/diodes) a DEDICATED fixed buffer
		// instead of the shared cutoutMipped. On a sub-level the shared buffer is flushed mid-accumulation
		// between block entities, so only one wheel-mount spring survives per flush (the "fly close -> spring
		// appears here, vanishes on others" + view-dependent garbage). A fixed buffer accumulates atomically —
		// same fix the simulated spring / laser / levitite already use. Rendered at AFTER_BLOCK_ENTITIES (the
		// stage where sub-level BEs draw; the dispatcher's endBatch flushes fixed buffers there too).
		VeilEventPlatform.INSTANCE.onVeilRegisterFixedBuffers(registry ->
				registry.registerFixedBuffer(VeilRenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES, OffroadRenderTypes.wheelMount()));
	}
}

package foundry.veil.api.event;

import net.minecraft.client.renderer.RenderType;
import org.jetbrains.annotations.Nullable;

/**
 * Minimal backport shim for Veil's fixed-buffer registration event.
 *
 * <p>In real Veil, registered render types get a persistent buffer that is drawn automatically at
 * the given stage. 1.20.1: LIVE — listeners registered through
 * {@code VeilEventPlatform#onVeilRegisterFixedBuffers} are queued and run on the render thread by
 * {@code foundry.veil.impl.client.render.VeilRenderTypeStageHandler}, which inserts each render
 * type into the vanilla {@code RenderBuffers} fixed-buffer map and ends its batch right after the
 * registered stage's {@link VeilRenderLevelStageEvent} listeners fire (upstream semantics). A
 * {@code null} stage falls back to {@link VeilRenderLevelStageEvent.Stage#AFTER_LEVEL}.</p>
 */
@FunctionalInterface
public interface VeilRegisterFixedBuffersEvent {

    void onRegisterFixedBuffers(Registry registry);

    interface Registry {

        void registerFixedBuffer(@Nullable VeilRenderLevelStageEvent.Stage stage, RenderType renderType);
    }
}

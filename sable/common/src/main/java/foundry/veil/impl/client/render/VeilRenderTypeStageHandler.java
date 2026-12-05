package foundry.veil.impl.client.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import dev.ryanhcode.sable.mixin.veil_shim.RenderBuffersAccessor;
import foundry.veil.api.event.VeilRegisterFixedBuffersEvent;
import foundry.veil.api.event.VeilRenderLevelStageEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.RenderType;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.SortedMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Backport of Veil's fixed-buffer stage handler (upstream: the platform
 * {@code NeoForgeRenderTypeStageHandler} / {@code FabricRenderTypeStageHandler}).
 *
 * <p>Upstream semantics, reproduced here 1:1:</p>
 * <ol>
 *   <li>{@code registerFixedBuffer(stage, renderType)} inserts the render type into the vanilla
 *   {@code RenderBuffers#fixedBuffers} map with a dedicated {@link BufferBuilder}. The vanilla
 *   {@code MultiBufferSource.Immediate} captured that same map instance at construction, so from
 *   then on geometry buffered for the type (by block-entity renderers, stage listeners, etc.)
 *   accumulates in its own builder instead of the shared fallback builder and is no longer
 *   interrupted/flushed when another render type starts a batch.</li>
 *   <li>After the {@code VeilRenderLevelStageEvent} listeners for a stage have run,
 *   {@code bufferSource.endBatch(renderType)} is called for every type registered at that stage,
 *   drawing the accumulated geometry at that exact point in the frame.</li>
 * </ol>
 *
 * <p>1.20.1 notes: registration listeners are queued from mod init (any thread) and lazily
 * processed on the render thread the first time a level render stage fires, because
 * {@code Minecraft#renderBuffers()} may not exist yet during mod construction. Geometry written
 * <b>before</b> vanilla's own parameterless {@code endBatch()} (which flushes all fixed buffers,
 * upstream included) draws there instead of at the registered stage — same divergence upstream has
 * on NeoForge — while geometry written by stage listeners <b>after</b> that point (the previously
 * invisible case: lock icons, staff overlay, late laser segments) is now flushed by step 2.</p>
 */
public final class VeilRenderTypeStageHandler {

    /** Fixed-buffer registration listeners not yet applied to the vanilla RenderBuffers. */
    private static final Queue<VeilRegisterFixedBuffersEvent> PENDING_LISTENERS = new ConcurrentLinkedQueue<>();
    /** Stage -&gt; render types whose fixed buffers are drawn (endBatch) right after that stage's listeners. */
    private static final Map<VeilRenderLevelStageEvent.Stage, List<RenderType>> STAGE_RENDER_TYPES = new ConcurrentHashMap<>();

    private VeilRenderTypeStageHandler() {
    }

    /**
     * Queues a fixed-buffer registration listener. Called by
     * {@link foundry.veil.platform.VeilEventPlatform#onVeilRegisterFixedBuffers} (mod-init time,
     * any thread); the listener runs on the render thread via {@link #processPendingRegistrations()}.
     */
    public static void addListener(final VeilRegisterFixedBuffersEvent listener) {
        PENDING_LISTENERS.add(listener);
    }

    /**
     * Runs queued registration listeners against the live {@code RenderBuffers}. Must be called on
     * the render thread; invoked at the top of {@code VeilEventPlatform#fireRenderLevelStage} so
     * buffers exist before any stage geometry of the frame is buffered.
     */
    public static void processPendingRegistrations() {
        VeilRegisterFixedBuffersEvent listener;
        while ((listener = PENDING_LISTENERS.poll()) != null) {
            listener.onRegisterFixedBuffers(VeilRenderTypeStageHandler::register);
        }
    }

    private static void register(@Nullable final VeilRenderLevelStageEvent.Stage stage, final RenderType renderType) {
        final RenderBuffers renderBuffers = Minecraft.getInstance().renderBuffers();
        final SortedMap<RenderType, BufferBuilder> fixedBuffers =
                ((RenderBuffersAccessor) renderBuffers).sable$getFixedBuffers();
        // 1.20.1 hazard guard: registrations apply lazily at the first stage fire of a frame, so in
        // principle the shared immediate could have an OPEN batch of exactly this type. Inserting
        // the type into fixedBuffers at that moment would orphan that batch: every later flush path
        // (getBuffer switch, endLastBatch, endBatch(type) via the now-dedicated builder) skips the
        // shared builder for fixed types, leaving it "started" forever — subsequent batches then
        // append into a stale vertex format and draw garbage. endBatch(type) BEFORE the insert
        // flushes the open batch exactly (vanilla-guarded no-op when nothing of this type is open).
        if (!fixedBuffers.containsKey(renderType)) {
            renderBuffers.bufferSource().endBatch(renderType);
        }
        // 1.20.1: BufferBuilder(int) instead of 1.21's ByteBufferBuilder; otherwise identical to upstream.
        fixedBuffers.putIfAbsent(renderType, new BufferBuilder(renderType.bufferSize()));

        // Upstream leaves null-stage types to vanilla's global endBatch. On Forge 1.20.1 the last
        // global flush happens before the late stages, so anchor null to AFTER_LEVEL to guarantee a
        // same-frame draw (no current consumer registers null).
        final VeilRenderLevelStageEvent.Stage flushStage =
                stage != null ? stage : VeilRenderLevelStageEvent.Stage.AFTER_LEVEL;
        ((CopyOnWriteArrayList<RenderType>) STAGE_RENDER_TYPES
                .computeIfAbsent(flushStage, unused -> new CopyOnWriteArrayList<>()))
                .addIfAbsent(renderType);
    }

    /**
     * Draws (ends) the fixed buffers registered for {@code stage}, in registration order. Called
     * after the stage's {@code VeilRenderLevelStageEvent} listeners have run — matches upstream's
     * post-event {@code endBatch} loop. No-op for types with nothing buffered.
     */
    public static void endStageBatches(final VeilRenderLevelStageEvent.Stage stage, final MultiBufferSource.BufferSource bufferSource) {
        final List<RenderType> renderTypes = STAGE_RENDER_TYPES.get(stage);
        if (renderTypes == null) {
            return;
        }
        for (final RenderType renderType : renderTypes) {
            bufferSource.endBatch(renderType);
        }
    }
}

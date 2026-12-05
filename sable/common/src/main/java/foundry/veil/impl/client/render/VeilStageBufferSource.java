package foundry.veil.impl.client.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ryanhcode.sable.mixin.veil_shim.BufferSourceAccessor;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Recording pass-through handed to {@code VeilRenderLevelStageEvent} listeners by
 * {@code VeilEventPlatform#fireRenderLevelStage} (1.20.1 shim only; upstream passes the raw
 * source and flushes nothing beyond its registered fixed buffers).
 *
 * <p>Problem this solves: listeners at the late Forge stages draw NON-fixed render types into the
 * shared fallback builder of the vanilla immediate, and nothing vanilla flushes them the same
 * frame (the late stages fire after vanilla's catch-all {@code endLastBatch}). The previous shim
 * answer — a blind {@code endLastBatch()} after listener dispatch — flushed whatever batch was
 * LAST STARTED on the shared builder, including partially-filled batches some unrelated renderer
 * (ghost/preview pass, sub-level global-BE pass) still had open mid-frame, drawing them at the
 * wrong point with the wrong GL state and leaving them missing at their real flush point.</p>
 *
 * <p>Exact mechanism instead: every {@link RenderType} a listener requests via
 * {@link #getBuffer(RenderType)} is recorded (insertion order); after the listeners return,
 * {@link #endRecordedBatches()} calls {@code endBatch(type)} for precisely those types. Vanilla's
 * {@code endBatch(RenderType)} is guarded ({@code lastState} equality + {@code startedBuffers}
 * membership, javap-verified on 1.20.1), so for a shared-builder type it only ever draws the
 * listener's own still-open batch and is a no-op in every other situation — it cannot touch an
 * unrelated renderer's batch of a different type. Types that own a dedicated fixed builder are
 * skipped: those are drawn by {@code VeilRenderTypeStageHandler#endStageBatches} (Veil-registered,
 * this stage), a later registered stage, or vanilla's own flush points — ending them here would
 * draw accumulated geometry early and reorder the frame. No recording &rarr; no flush at all.</p>
 *
 * <p>The event signature exposes the concrete {@code MultiBufferSource.BufferSource}, so this is a
 * subclass rather than an interface wrapper. Every public method ({@code getBuffer},
 * {@code endBatch()}, {@code endBatch(RenderType)}, {@code endLastBatch} — the complete 1.20.1
 * public surface, javap-verified) delegates to the real source, so the inherited super-state is
 * never consulted; the super constructor is still seeded with the delegate's own builder and
 * fixed-buffer map (via {@link BufferSourceAccessor}) as a defensive measure.</p>
 */
public final class VeilStageBufferSource extends MultiBufferSource.BufferSource {

    private final MultiBufferSource.BufferSource delegate;
    private final Map<RenderType, BufferBuilder> delegateFixedBuffers;
    /** Render types listeners requested this dispatch, in first-request order. */
    private final Set<RenderType> recordedTypes = new LinkedHashSet<>();

    public VeilStageBufferSource(final MultiBufferSource.BufferSource delegate) {
        // 1.20.1: seed the (unused) inherited fields with the delegate's real builder/map so no
        // code path can ever observe inconsistent state; all public methods below delegate.
        super(((BufferSourceAccessor) delegate).sable$getSharedBuilder(),
                ((BufferSourceAccessor) delegate).sable$getFixedBuffers());
        this.delegate = delegate;
        this.delegateFixedBuffers = ((BufferSourceAccessor) delegate).sable$getFixedBuffers();
    }

    @Override
    public VertexConsumer getBuffer(final RenderType renderType) {
        this.recordedTypes.add(renderType);
        return this.delegate.getBuffer(renderType);
    }

    @Override
    public void endLastBatch() {
        this.delegate.endLastBatch();
    }

    @Override
    public void endBatch() {
        // Listener flushed everything itself; nothing of its own can still be pending.
        this.recordedTypes.clear();
        this.delegate.endBatch();
    }

    @Override
    public void endBatch(final RenderType renderType) {
        // Listener flushed this type itself; drop the record (re-added if it draws more).
        this.recordedTypes.remove(renderType);
        this.delegate.endBatch(renderType);
    }

    /**
     * Ends exactly the shared-builder batches the listeners requested, in first-request order.
     * Called once by {@code VeilEventPlatform#fireRenderLevelStage} after listener dispatch,
     * before {@code VeilRenderTypeStageHandler#endStageBatches} (whose ordering is unchanged).
     */
    public void endRecordedBatches() {
        if (this.recordedTypes.isEmpty()) {
            return;
        }
        for (final RenderType renderType : this.recordedTypes) {
            // Dedicated fixed builders (Veil-registered or vanilla sheets) are drawn at their own
            // flush points; ending them here would draw accumulated geometry out of order.
            if (this.delegateFixedBuffers.containsKey(renderType)) {
                continue;
            }
            // Guarded by vanilla: draws only if this type's shared batch is still the open one.
            this.delegate.endBatch(renderType);
        }
        this.recordedTypes.clear();
    }
}

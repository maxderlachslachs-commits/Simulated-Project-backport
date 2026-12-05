package dev.ryanhcode.sable.mixin.plot.serialization;

import dev.ryanhcode.sable.mixinterface.plot.serialization.LevelChunkTicksExtension;
import net.minecraft.world.ticks.LevelChunkTicks;
import net.minecraft.world.ticks.SavedTick;
import net.minecraft.world.ticks.ScheduledTick;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;
import java.util.Set;

@Mixin(LevelChunkTicks.class)
public class LevelChunkTicksMixin<T> implements LevelChunkTicksExtension<T> {

    @Shadow
    private @Nullable List<SavedTick<T>> pendingTicks;

    @Shadow
    @Final
    private Set<ScheduledTick<?>> ticksPerPosition;

    /**
     * 1.20.1: upstream only has the vanilla branch below, which writes LevelChunkTicks' own fields
     * directly — it is the body of the {@code LevelChunkTicks(List)} constructor, applied to an
     * instance that already exists.
     *
     * <p>Lithium-family mods (Radium) reimplement this class on top of their own structures: their
     * constructor hook drains {@code pendingTicks} into an int set of their own and then explicitly
     * assigns {@code ticksPerPosition = null}. Writing the vanilla fields there throws
     * {@code NullPointerException: Cannot invoke "java.util.Set.add(Object)"} while a sub-level is
     * loading, and even guarded it would write state their implementation never reads.</p>
     *
     * <p>So when the vanilla set is gone, the saved ticks go in through {@code schedule} instead,
     * which every implementation has to provide. That unpacks them immediately rather than leaving
     * them pending, exactly as {@code LevelChunkTicks#unpack} would do a moment later — including its
     * sub-tick ordering, which starts at minus the tick count so restored ticks keep their relative
     * order. Nothing is left in {@code pendingTicks}, so a later unpack cannot schedule them twice.</p>
     */
    @SuppressWarnings("unchecked")
    @Override
    public void sable$copy(final LevelChunkTicks<T> ticks, final long gameTime) {
        final List<SavedTick<T>> saved = ((LevelChunkTicksMixin<T>) (Object) ticks).pendingTicks;

        if (saved == null || saved.isEmpty()) {
            return;
        }

        if (this.ticksPerPosition == null) {
            final LevelChunkTicks<T> self = (LevelChunkTicks<T>) (Object) this;
            int subTickOrder = -saved.size();

            for (final SavedTick<T> savedTick : saved) {
                self.schedule(savedTick.unpack(gameTime, subTickOrder++));
            }

            return;
        }

        this.pendingTicks = saved;
        for (final SavedTick<T> savedTick : saved) {
            this.ticksPerPosition.add(ScheduledTick.probe(savedTick.type(), savedTick.pos()));
        }
    }
}

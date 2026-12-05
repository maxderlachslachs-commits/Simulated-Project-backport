package dev.ryanhcode.sable.mixinterface.plot.serialization;

import net.minecraft.world.ticks.LevelChunkTicks;

public interface LevelChunkTicksExtension<T> {

    /**
     * 1.20.1: {@code gameTime} is not in upstream's signature. It is needed only when a Lithium-family
     * mod has replaced the tick container's internals, where the saved ticks have to be scheduled
     * immediately instead of being parked as pending — see the implementing mixin.
     */
    void sable$copy(final LevelChunkTicks<T> ticks, final long gameTime);
}

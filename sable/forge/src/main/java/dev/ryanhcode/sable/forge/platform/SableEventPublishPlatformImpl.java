package dev.ryanhcode.sable.forge.platform;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.forge.event.ForgeSablePostPhysicsTickEvent;
import dev.ryanhcode.sable.forge.event.ForgeSablePrePhysicsTickEvent;
import dev.ryanhcode.sable.forge.event.ForgeSableSubLevelContainerReadyEvent;
import dev.ryanhcode.sable.platform.SableEventPublishPlatform;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import org.jetbrains.annotations.ApiStatus;

/**
 * Publishes Sable's events onto the Forge game event bus.
 *
 * <p>In the backport, {@link SableEventPublishPlatform} extends the functional event interfaces
 * directly, so this impl implements {@code onSubLevelContainerReady} / {@code prePhysicsTick} /
 * {@code postPhysicsTick} as the publish hooks called from common code.</p>
 */
@ApiStatus.Internal
public class SableEventPublishPlatformImpl implements SableEventPublishPlatform {

    /**
     * Called when a sub-level container is ready to use.
     *
     * @param level     The level instance
     * @param container The sub-level container that is ready
     */
    @Override
    public void onSubLevelContainerReady(final Level level, final SubLevelContainer container) {
        MinecraftForge.EVENT_BUS.post(new ForgeSableSubLevelContainerReadyEvent(level, container));
    }

    /**
     * Fired before Sable's {@link SubLevelPhysicsSystem} runs a physics tick.
     *
     * @param physicsSystem the physics system running the physics tick
     * @param timeStep      the time step of this physics tick [s]
     */
    @Override
    public void prePhysicsTick(final SubLevelPhysicsSystem physicsSystem, final double timeStep) {
        MinecraftForge.EVENT_BUS.post(new ForgeSablePrePhysicsTickEvent(physicsSystem, timeStep));
    }

    /**
     * Fired when Sable's {@link SubLevelPhysicsSystem} is complete with a physics tick.
     *
     * @param physicsSystem the physics system running the physics tick
     * @param timeStep      the time step of this physics tick [s]
     */
    @Override
    public void postPhysicsTick(final SubLevelPhysicsSystem physicsSystem, final double timeStep) {
        MinecraftForge.EVENT_BUS.post(new ForgeSablePostPhysicsTickEvent(physicsSystem, timeStep));
    }
}

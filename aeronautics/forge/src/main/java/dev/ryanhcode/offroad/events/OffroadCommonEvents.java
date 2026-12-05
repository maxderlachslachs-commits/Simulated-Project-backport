package dev.ryanhcode.offroad.events;

import com.simibubi.create.AllBlocks;
import dev.ryanhcode.offroad.content.blocks.wheel_mount.WheelMountBlockEntity;
import dev.ryanhcode.offroad.content.components.TireLike;
import dev.ryanhcode.offroad.handlers.client.MultiMiningClientHandler;
import dev.ryanhcode.offroad.handlers.server.MultiMiningServerManager;
import dev.ryanhcode.offroad.index.OffroadDataComponents;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

public class OffroadCommonEvents {

    // 1.20.1: NeoForge's ModifyDefaultComponentsEvent/DataComponentPatch do not exist (data
    // components are 1.20.5+) — the Create-wheel tire defaults register directly into the
    // OffroadDataComponents NBT shim. Called once from the OffroadNeoForge loader ctor.
    public static void registerDefaultComponents() {
        OffroadDataComponents.TIRE.registerDefault(AllBlocks.FLYWHEEL.asItem(), TireLike.FLYWHEEL);
        OffroadDataComponents.TIRE.registerDefault(AllBlocks.LARGE_WATER_WHEEL.asItem(), TireLike.LARGE_WATER_WHEEL);
        OffroadDataComponents.TIRE.registerDefault(AllBlocks.CRUSHING_WHEEL.asItem(), TireLike.CRUSHING_WHEEL);
        OffroadDataComponents.TIRE.registerDefault(AllBlocks.WATER_WHEEL.asItem(), TireLike.WATER_WHEEL);
        OffroadDataComponents.TIRE.registerDefault(AllBlocks.MECHANICAL_ROLLER.asItem(), TireLike.MECHANICAL_ROLLER);
    }

    public static void physicsTick(final SubLevelPhysicsSystem physicsSystem, final double timeStep) {
        final ServerLevel level = physicsSystem.getLevel();
        WheelMountBlockEntity.applyAllBatchedForces(level, timeStep);
    }

    public static void tickLevelEvent(final Level level) {
        if (!level.isClientSide) {
            MultiMiningServerManager.tick(level);
        } else {
            MultiMiningClientHandler.tick(level);
        }
    }
}

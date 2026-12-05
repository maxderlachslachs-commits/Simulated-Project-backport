package dev.ryanhcode.sable.forge.platform;

import dev.ryanhcode.sable.platform.SablePlatform;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

@ApiStatus.Internal
public class SablePlatformImpl implements SablePlatform {

    @Override
    public boolean isWrappedLevel(@Nullable final Level level) {
        // NeoForge checked `level instanceof net.createmod.catnip.levelWrappers.WrappedServerLevel`
        // when Create is present. Create is not on the Forge backport classpath yet (Phase 1+),
        // so there is no wrapped-level type to test against.
        // TODO Phase1-create: once Create is a dependency, restore the WrappedServerLevel check
        //  (guarded by LoadingModList.get().getModFileById("create") != null).
        return false;
    }

    @Override
    public boolean isBlockstateLadder(final BlockState state, final Level level, final BlockPos pos, final LivingEntity entity) {
        // NeoForge: net.neoforged.neoforge.common.CommonHooks.isLivingOnLadder(...)
        // Forge 1.20.1: net.minecraftforge.common.ForgeHooks.isLivingOnLadder(...)
        return ForgeHooks.isLivingOnLadder(state, level, pos, entity).isPresent();
    }
}

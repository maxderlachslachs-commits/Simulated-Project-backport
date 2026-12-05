package dev.simulated_team.simulated.neoforge.mixin.multiloader;

import dev.simulated_team.simulated.multiloader.CommonRedstoneBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.state.BlockState;
// 1.20.1: NeoForge's IBlockExtension -> Forge's IForgeBlock (same shouldCheckWeakPower /
// canConnectRedstone hook signatures).
import net.minecraftforge.common.extensions.IForgeBlock;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(CommonRedstoneBlock.class)
public interface CommonRedstoneBlockMixin extends CommonRedstoneBlock, IForgeBlock {

    @Override
    default boolean shouldCheckWeakPower(final BlockState state, final SignalGetter level, final BlockPos pos, final Direction side) {
        return this.commonCheckWeakPower(state, level, pos, side);
    }

    @Override
    default boolean canConnectRedstone(final BlockState state, final BlockGetter level, final BlockPos pos, @Nullable final Direction direction) {
        return this.commonConnectRedstone(state, level, pos, direction);
    }
}

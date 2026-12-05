package dev.simulated_team.simulated.mixin.accessor;

import com.simibubi.create.foundation.data.CreateBlockEntityBuilder;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.util.NonNullPredicate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CreateBlockEntityBuilder.class)
public interface CreateBlockEntityBuilderAccessor<T extends BlockEntity, P> {

    // 1.20.1: mod-class fields - remap=false
    @Accessor(remap = false)
    NonNullSupplier<SimpleBlockEntityVisualizer.Factory<T>> getVisualFactory();

    // 1.20.1: Create 6.0.8 declares renderNormally as a Forge NonNullPredicate, not java.util Predicate
    @Accessor(remap = false)
    NonNullPredicate<T> getRenderNormally();

}

package dev.ryanhcode.sable.mixin.assembly;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Clearable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin extends BaseContainerBlockEntity implements Clearable {

    @Shadow @Final private Object2IntOpenHashMap<ResourceLocation> recipesUsed;

    @Shadow protected NonNullList<ItemStack> items;

    protected AbstractFurnaceBlockEntityMixin(final BlockEntityType<?> blockEntityType, final BlockPos blockPos, final BlockState blockState) {
        super(blockEntityType, blockPos, blockState);
    }

    // 1.20.1: BaseContainerBlockEntity does not provide clearContent(); the furnace owns `items`.
    // Replicate AbstractFurnaceBlockEntity#clearContent (this.items.clear()) instead of super.clearContent().
    @Override
    public void clearContent() {
        this.items.clear();
        this.recipesUsed.clear();
    }

}

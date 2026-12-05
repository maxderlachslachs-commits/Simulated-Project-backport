package dev.ryanhcode.sable.mixin.entity.entity_kicking;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Supplier;

@Mixin(Block.class)
public abstract class BlockMixin {

    /**
     * When a block on a sub-level is dropped as an item, spawn it with the sub-level-inverse velocity so the
     * {@code entity_kicking.ServerLevelMixin} can later relocate it into the world correctly.
     *
     * <p><b>1.20.1 fix:</b> upstream used {@code @Inject} with {@code LocalCapture.CAPTURE_FAILHARD} capturing the
     * {@code (yOffset, x, y, z)} locals of {@code Block.popResource(Level,BlockPos,ItemStack)}. That local table
     * does not match on Forge 1.20.1, so under the backport's {@code defaultRequire:0} the injector SILENTLY DIED
     * — vanilla then dropped the item at plot-local coordinates with un-inverted velocity, which surfaced as the
     * "piston pops the block off as an item / dupe" bug. Rewritten as a {@code @WrapOperation} on the inner
     * {@code popResource(Level,Supplier,ItemStack)} call, taking only the method-argument {@link BlockPos} via
     * {@code @Local(argsOnly)} — no bytecode-body local capture, so it binds reliably on 1.20.1.</p>
     */
    @WrapOperation(method = "popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;popResource(Lnet/minecraft/world/level/Level;Ljava/util/function/Supplier;Lnet/minecraft/world/item/ItemStack;)V"))
    private static void sable$popResourceFromFace(final Level level, final Supplier<ItemEntity> supplier, final ItemStack itemStack, final Operation<Void> original, @Local(argsOnly = true) final BlockPos blockPos) {
        final SubLevel subLevel = Sable.HELPER.getContaining(level, blockPos);
        if (subLevel == null) {
            original.call(level, supplier, itemStack);
            return;
        }

        original.call(level, (Supplier<ItemEntity>) () -> {
            final ItemEntity itemEntity = supplier.get();
            final Vec3 deltaMovement = subLevel.logicalPose().transformNormalInverse(itemEntity.getDeltaMovement());
            itemEntity.setDeltaMovement(deltaMovement);
            return itemEntity;
        }, itemStack);
    }
}

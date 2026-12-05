package dev.ryanhcode.sable.forge.mixin.compatibility.create.redstone_contacts;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.content.redstone.contact.RedstoneContactBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.block.WrenchableDirectionalBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntityTicker;
import dev.ryanhcode.sable.forge.mixinhelper.compatibility.create.redstone_contact.RedstoneContactBlockEntity;
import dev.ryanhcode.sable.forge.mixinhelper.compatibility.create.redstone_contact.RedstoneContactBlockEntityTypeGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

// 1.20.1: getBlockEntityClass/getBlockEntityType are Create-owned (IBE), getTicker is vanilla
// EntityBlock#m_142354_ - loom's inheritance propagation renames the declaration for us because the
// mixin declares WrenchableDirectionalBlock + IBE (which extends EntityBlock).
@Mixin(value = RedstoneContactBlock.class, remap = false)
public class RedstoneContactBlockMixin extends WrenchableDirectionalBlock implements IBE<RedstoneContactBlockEntity> {

    @Unique
    private static final AllBlockEntityTypes sable$cursed = new AllBlockEntityTypes();

    public RedstoneContactBlockMixin(final Properties properties) {
        super(properties);
    }

    @Override
    public Class<RedstoneContactBlockEntity> getBlockEntityClass() {
        return RedstoneContactBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends RedstoneContactBlockEntity> getBlockEntityType() {
        return ((RedstoneContactBlockEntityTypeGetter) sable$cursed).sable$getRedstoneContactType().get();
    }

    // 1.20.1: no IBE.super.getTicker here. Mixin 0.8.5 rebinds an interface super call made from a mixin
    // (MixinTargetContext#updateBinding, active because Block has mixins in its hierarchy) to the
    // *target* class while keeping the InterfaceMethodref tag, so the merged code invoked
    // RedstoneContactBlock#m_142354_ on itself and crashed the server with "must be Methodref
    // constant" as soon as a contact's block entity entered a chunk (placed, loaded, or built by a
    // structure). IBE's default body is inlined instead - the block entity is a SmartBlockEntity,
    // so it always yields a SmartBlockEntityTicker.
    @Override
    public <S extends BlockEntity> BlockEntityTicker<S> getTicker(final Level level, final BlockState p_153213_, final BlockEntityType<S> p_153214_) {
        if (!level.isClientSide) {
            return new SmartBlockEntityTicker<>();
        } else {
            return null;
        }
    }
}

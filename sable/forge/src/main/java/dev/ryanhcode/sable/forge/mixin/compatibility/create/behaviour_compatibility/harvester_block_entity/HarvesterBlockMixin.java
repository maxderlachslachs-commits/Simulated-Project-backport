package dev.ryanhcode.sable.forge.mixin.compatibility.create.behaviour_compatibility.harvester_block_entity;

import com.simibubi.create.content.contraptions.actors.AttachedActorBlock;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterBlock;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import dev.ryanhcode.sable.forge.mixinhelper.compatibility.create.harvester.HarvesterTicker;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

// 1.20.1: getTicker is EntityBlock#m_142354_ on the SRG runtime. The mixin declares AttachedActorBlock
// + IBE (which extends EntityBlock), so loom's inheritance propagation renames this declaration to
// m_142354_ in the remapped jar - the same mechanism that renames saveWithoutId in
// AbstractContraptionEntityMixin.
@Mixin(value = HarvesterBlock.class, remap = false)
public abstract class HarvesterBlockMixin extends AttachedActorBlock implements IBE<HarvesterBlockEntity> {
    protected HarvesterBlockMixin(final Properties properties) {
        super(properties);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Override
    public <S extends BlockEntity> BlockEntityTicker<S> getTicker(final Level level, final BlockState state, final BlockEntityType<S> blockEntityType) {
        if (level.isClientSide) {
            return new HarvesterTicker();
        } else {
            return null;
        }
    }
}

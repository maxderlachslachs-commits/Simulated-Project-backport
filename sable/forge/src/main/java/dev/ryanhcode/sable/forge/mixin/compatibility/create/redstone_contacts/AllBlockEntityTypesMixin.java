package dev.ryanhcode.sable.forge.mixin.compatibility.create.redstone_contacts;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import dev.ryanhcode.sable.forge.mixinhelper.compatibility.create.redstone_contact.RedstoneContactBlockEntity;
import dev.ryanhcode.sable.forge.mixinhelper.compatibility.create.redstone_contact.RedstoneContactBlockEntityTypeGetter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

// 1.20.1: STATIC field initialisers ARE merged into the target's <clinit> by Mixin (only @Unique
// *instance* primitives are dropped on this toolchain), and the mixin's clinit runs after Create's
// own, so REGISTRATE/AllBlocks are both initialised by the time this registers.
@Mixin(value = AllBlockEntityTypes.class, remap = false)
public class AllBlockEntityTypesMixin implements RedstoneContactBlockEntityTypeGetter {

    @Shadow
    @Final
    private static CreateRegistrate REGISTRATE;

    @Unique
    private static final BlockEntityEntry<RedstoneContactBlockEntity> sable$REDSTONE_CONTACT = REGISTRATE
            .blockEntity("redstone_contact", RedstoneContactBlockEntity::new)
            .validBlock(AllBlocks.REDSTONE_CONTACT)
            .register();


    @Override
    public BlockEntityEntry<RedstoneContactBlockEntity> sable$getRedstoneContactType() {
        return sable$REDSTONE_CONTACT;
    }
}

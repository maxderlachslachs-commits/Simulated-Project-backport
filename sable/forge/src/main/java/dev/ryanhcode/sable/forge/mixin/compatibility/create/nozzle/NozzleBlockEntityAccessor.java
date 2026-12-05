package dev.ryanhcode.sable.forge.mixin.compatibility.create.nozzle;

import com.simibubi.create.content.kinetics.fan.NozzleBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = NozzleBlockEntity.class, remap = false)
public interface NozzleBlockEntityAccessor {

    @Accessor("range")
    float getRange();

}

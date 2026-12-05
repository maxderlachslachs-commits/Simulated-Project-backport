package dev.ryanhcode.sable.forge.mixin.compatibility.create.schematics;

import dev.ryanhcode.sable.forge.mixinterface.compatibility.create.schematics.SchematicLevelExtension;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;

/**
 * Storage slot for the sub-levels captured in / to be placed with a schematic.
 */
// 1.20.1: lazily initialised instead of using a field initializer — Mixin does not reliably carry
// @Unique field initializers into every target constructor in this toolchain.
@Mixin(value = SchematicLevel.class, remap = false)
public class SchematicLevelMixin implements SchematicLevelExtension {

    @Unique
    private List<SchematicLevelExtension.SchematicSubLevel> sable$subLevels;

    @Override
    public List<SchematicLevelExtension.SchematicSubLevel> sable$getSubLevels() {
        if (this.sable$subLevels == null) {
            this.sable$subLevels = new ObjectArrayList<>();
        }
        return this.sable$subLevels;
    }

}

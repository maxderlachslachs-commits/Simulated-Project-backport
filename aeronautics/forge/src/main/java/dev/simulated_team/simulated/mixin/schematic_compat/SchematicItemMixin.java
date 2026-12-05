package dev.simulated_team.simulated.mixin.schematic_compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.schematics.SchematicItem;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.util.SimSchematicCompat;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 1.20.1: schematics saved on 1.21 load as an empty or broken structure on 1.20.1; rewrite their NBT
// to the 1.20.1 layout right before StructureTemplate reads it (see SimSchematicCompat).
@Mixin(SchematicItem.class)
public class SchematicItemMixin {

    @WrapOperation(method = "loadSchematic", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;load(Lnet/minecraft/core/HolderGetter;Lnet/minecraft/nbt/CompoundTag;)V", remap = true), remap = false)
    private static void simulated$convertLegacySchematic(final StructureTemplate template, final HolderGetter<Block> blockGetter, final CompoundTag nbt, final Operation<Void> original) {
        if (SimSchematicCompat.needsConversion(nbt)) {
            final SimSchematicCompat.Result result = SimSchematicCompat.convert(nbt);
            Simulated.LOGGER.info("[SCHEMATIC-COMPAT] Migrated a 1.21 schematic while loading it — {}", result);
            if (!result.missingBlocks.isEmpty()) {
                Simulated.LOGGER.warn("[SCHEMATIC-COMPAT] {} palette entr{} not present in this installation and will place as air: {}",
                        result.missingBlocks.size(),
                        result.missingBlocks.size() == 1 ? "y is" : "ies are",
                        SimSchematicCompat.describeMissing(result.missingBlocks, 12));
            }
        }

        original.call(template, blockGetter, nbt);
    }
}

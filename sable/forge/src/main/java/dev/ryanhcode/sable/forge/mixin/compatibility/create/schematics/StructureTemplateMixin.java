package dev.ryanhcode.sable.forge.mixin.compatibility.create.schematics;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.forge.mixinterface.compatibility.create.schematics.StructureTemplateExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.util.SableNBTUtils;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.UUID;

/**
 * Reads the nested {@code sub_levels} list back out of a saved schematic, and keeps entities that
 * do not belong to the captured sub-level out of the template.
 */
// 1.20.1: vanilla target -> the mixin is remapped normally (load == m_246595_, fillEntityList == m_74500_).
@Mixin(StructureTemplate.class)
public abstract class StructureTemplateMixin implements StructureTemplateExtension {

    @Unique
    private List<SubLevelTemplate> sable$subLevelTemplates;

    @Inject(method = "load", at = @At("TAIL"))
    private void sable$load(final HolderGetter<Block> holderGetter, final CompoundTag tag, final CallbackInfo ci) {
        final ListTag subLevelTags = tag.getList("sub_levels", CompoundTag.TAG_COMPOUND);

        for (final Tag subLevelTag : subLevelTags) {
            final CompoundTag subLevelCompound = (CompoundTag) subLevelTag;
            final StructureTemplate t = new StructureTemplate();

            t.load(holderGetter, subLevelCompound);

            final UUID uuid = subLevelCompound.getUUID("uuid");
            final Vector3d position = SableNBTUtils.readVector3d(subLevelCompound.getCompound("position"));
            final Quaterniond orientation = SableNBTUtils.readQuaternion(subLevelCompound.getCompound("orientation"));

            this.sable$getSubLevels().add(new SubLevelTemplate(uuid, position, orientation, t));
        }
    }

    @Inject(method = "fillEntityList", at = @At(value = "INVOKE", target = "Ljava/util/List;clear()V", remap = false))
    private void sable$fillEntityList(final Level level,
                                      final BlockPos minPos,
                                      final BlockPos maxPos,
                                      final CallbackInfo ci,
                                      @Local final List<Entity> entities) {
        final ActiveSableCompanion helper = Sable.HELPER;
        final SubLevel schematicSubLevel = helper.getContaining(level, minPos);

        entities.removeIf(entity -> {
            final SubLevel entitySubLevel = helper.getContaining(entity);
            return !(entitySubLevel == schematicSubLevel || helper.getTrackingSubLevel(entity) == schematicSubLevel);
        });
    }

    @Override
    public List<SubLevelTemplate> sable$getSubLevels() {
        if (this.sable$subLevelTemplates == null) {
            this.sable$subLevelTemplates = new ObjectArrayList<>();
        }
        return this.sable$subLevelTemplates;
    }
}

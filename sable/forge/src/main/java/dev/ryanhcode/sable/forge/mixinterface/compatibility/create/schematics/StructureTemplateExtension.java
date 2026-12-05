package dev.ryanhcode.sable.forge.mixinterface.compatibility.create.schematics;

import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.List;
import java.util.UUID;

/**
 * Attached to vanilla {@link StructureTemplate} so the nested {@code sub_levels} list of a sable
 * schematic survives load/save.
 */
public interface StructureTemplateExtension {

    List<SubLevelTemplate> sable$getSubLevels();

    record SubLevelTemplate(UUID uuid, Vector3d position, Quaterniond orientation, StructureTemplate template) { }
}

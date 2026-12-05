package dev.ryanhcode.sable.forge.mixinterface.compatibility.create.schematics;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.List;
import java.util.UUID;

/**
 * Attached to catnip's {@link SchematicLevel} so a schematic can carry the sub-levels (ships) that
 * were captured inside its bounds.
 */
public interface SchematicLevelExtension {

    List<SchematicSubLevel> sable$getSubLevels();

    record SchematicSubLevel(UUID uuid, Vector3d position, Quaterniond orientation, SchematicLevel level) { }
}

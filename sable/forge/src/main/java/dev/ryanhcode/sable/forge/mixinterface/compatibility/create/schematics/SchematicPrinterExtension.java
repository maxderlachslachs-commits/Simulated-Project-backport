package dev.ryanhcode.sable.forge.mixinterface.compatibility.create.schematics;

import net.createmod.catnip.levelWrappers.SchematicLevel;

/**
 * Exposes the private {@code blockReader} of Create's SchematicPrinter so the place packet can read
 * the sub-levels that came with the loaded schematic.
 */
public interface SchematicPrinterExtension {

    SchematicLevel sable$getSchematicLevel();
}

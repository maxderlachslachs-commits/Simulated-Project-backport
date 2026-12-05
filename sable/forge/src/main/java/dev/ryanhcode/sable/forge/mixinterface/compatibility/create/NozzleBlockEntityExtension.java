package dev.ryanhcode.sable.forge.mixinterface.compatibility.create;

import net.minecraft.core.Direction;

import java.util.EnumSet;

public interface NozzleBlockEntityExtension {
    EnumSet<Direction> sable$getValidDirections();
}

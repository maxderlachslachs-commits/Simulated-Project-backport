package dev.ryanhcode.sable.forge.mixinhelper.entity;

import net.minecraft.world.phys.Vec3;

/**
 * 1.20.1 backport: verbatim from upstream
 * {@code neoforge/.../dev/ryanhcode/sable/neoforge/mixinhelper/entity/SableInterimCalculation.java} (lines 1-9).
 */
public class SableInterimCalculation {
    public double fluidHeight = 0.0;
    public Vec3 flowVector = Vec3.ZERO;
    public int blockCount = 0;
}

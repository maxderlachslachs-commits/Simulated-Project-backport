package dev.simulated_team.simulated.multiloader.tanks;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/**
 * A loader-independent representation of a fluid
 *
 * <p>1.20.1: fluid data components ({@code DataComponentMap}) do not exist before 1.20.5 — the
 * attached data is carried as a fluid NBT {@link CompoundTag} (matching Forge 1.20.1's
 * {@code FluidStack} tag) instead. Constructor/read/write shapes are otherwise unchanged.</p>
 */
public class CFluidType {

    public final Fluid fluid;
    CompoundTag data;

    public CFluidType(final ResourceLocation type, @Nullable final CompoundTag data) {
        this.fluid = BuiltInRegistries.FLUID.get(type);
        this.data = data;
    }

    public CFluidType(final Fluid type, @Nullable final CompoundTag data) {
        this.fluid = type;
        this.data = data;
    }

    public boolean isBlank() {
        return this.equals(BLANK);
    }

    public static final CFluidType BLANK = new CFluidType(Fluids.EMPTY, null);

    /**
     * 1.20.1: exposes the carried fluid NBT so the Forge {@code FluidStack} wrapper can round-trip it.
     */
    @Nullable
    public CompoundTag getData() {
        return this.data;
    }

    /**
     * 1.20.1: upstream 1.3.1 turned this class into a record, so callers use the accessor shape.
     * Kept as plain methods here because the record's component type ({@code DataComponentPatch})
     * has no pre-1.20.5 equivalent.
     */
    public Fluid fluid() {
        return this.fluid;
    }

    @Nullable
    public CompoundTag data() {
        return this.data;
    }

    public CompoundTag write() {
        final CompoundTag tag = new CompoundTag();
        tag.putString("Fluid", BuiltInRegistries.FLUID.getKey(this.fluid).toString());
        if (this.data != null) {
            // 1.20.1: DataComponentMap.CODEC round-trip -> plain NBT copy
            tag.put("data", this.data.copy());
        }
        return tag;
    }

    public static CFluidType read(final CompoundTag tag) {
        CompoundTag map = null;
        if (tag.contains("data")) {
            map = tag.getCompound("data").copy();
        }

        // 1.20.1: ResourceLocation.parse(String) does not exist -> new ResourceLocation(String)
        return new CFluidType(new ResourceLocation(tag.getString("Fluid")), map);
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }

        if (obj instanceof final CFluidType other) {
            // both haves tag, or both no haves tag
            if ((this.data == null) == (other.data == null)) {
                return this.fluid.isSame(other.fluid) && (this.data == null || this.data.equals(other.data));
            }
        }
        return false;
    }
}

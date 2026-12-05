package dev.simulated_team.simulated.multiloader.tanks.neoforge;

import dev.simulated_team.simulated.multiloader.tanks.CFluidType;
import dev.simulated_team.simulated.multiloader.tanks.SingleTank;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.NotNull;

// 1.20.1: net.neoforged.neoforge.fluids -> net.minecraftforge.fluids (same FluidTank template shape).
public class SingleTankWrapper extends FluidTank {
    private final SingleTank tank;

    public SingleTankWrapper(final SingleTank tank) {
        super((int) tank.capacity);
        this.tank = tank;
    }

    public static FluidStack fromCType(final CFluidType type, final int amount) {
        // 1.20.1: FluidStack(Holder<Fluid>, int) -> FluidStack(Fluid, int, CompoundTag); the CFluidType
        // data is a CompoundTag on 1.20.1 and maps directly onto the Forge FluidStack tag.
        return new FluidStack(type.fluid, amount, type.getData());
    }

    public static CFluidType toCType(final FluidStack stack) {
        // 1.20.1: getComponents() -> getTag()
        return new CFluidType(stack.getFluid(), stack.getTag());
    }

    @Override
    public int fill(final FluidStack resource, final FluidAction action) {
        return (int) this.tank.insert(toCType(resource), resource.getAmount(), action.simulate());
    }

    @Override
    public @NotNull FluidStack drain(final int maxDrain, final FluidAction action) {
        return fromCType(this.tank.type, (int) this.tank.extract(this.tank.type, maxDrain, action.simulate()));
    }

    @Override
    public @NotNull FluidStack getFluid() {
        return fromCType(this.tank.type, (int) this.tank.amount);
    }
}

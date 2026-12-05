package dev.ryanhcode.sable.forge.mixin.compatibility.create.flywheel;

import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.flywheel.FlywheelBlockEntity;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelReactionWheel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.20.1: SmartBlockEntity#write/#read take (CompoundTag, boolean) - no HolderLookup.Provider.
@Mixin(value = FlywheelBlockEntity.class, remap = false)
public abstract class FlywheelBlockEntityMixin extends KineticBlockEntity implements BlockEntitySubLevelReactionWheel {

    @Unique
    private float sable$smoothedSpeed;

    public FlywheelBlockEntityMixin(final BlockEntityType<?> arg, final BlockPos arg2, final BlockState arg3) {
        super(arg, arg2, arg3);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    public void sable$tick(final CallbackInfo ci) {
        this.sable$smoothedSpeed += (this.speed - this.sable$smoothedSpeed) / 32f;
    }

    @Inject(method = "write", at = @At("TAIL"))
    public void sable$write(final CompoundTag compound, final boolean clientPacket, final CallbackInfo ci) {
        compound.putFloat("SmoothedSpeed", this.sable$smoothedSpeed);
    }

    @Inject(method = "read", at = @At("TAIL"))
    public void sable$read(final CompoundTag compound, final boolean clientPacket, final CallbackInfo ci) {
        this.sable$smoothedSpeed = compound.getFloat("SmoothedSpeed");
    }

    @Override
    public void sable$getAngularVelocity(final Vector3d v) {
        final Direction.Axis axis = ((IRotate) this.getBlockState().getBlock()).getRotationAxis(this.getBlockState());
        final Direction dir = Direction.get(Direction.AxisDirection.NEGATIVE, axis);
        final float angularSpeed = this.sable$smoothedSpeed * (float) (Math.PI * 2.0) / 60f;
        v.set(dir.getStepX(), dir.getStepY(), dir.getStepZ()).mul(angularSpeed);
    }

    // 1.20.1: BlockEntitySubLevelReactionWheel renames the vanilla-colliding accessor; bridge it.
    @Override
    public BlockState reactionWheel$blockState() {
        return this.getBlockState();
    }
}

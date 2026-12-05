package dev.ryanhcode.sable.forge.mixin.compatibility.create.behaviour_compatibility.harvester_block_entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterBlockEntity;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterRenderer;
import dev.ryanhcode.sable.forge.mixinhelper.compatibility.create.harvester.HarvesterLerpedSpeed;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 1.20.1: renderSafe(HarvesterBlockEntity, F, PoseStack, MultiBufferSource, I, I) and the static
// transform(Level, Direction, SuperByteBuffer, F, Vec3) both verified in create 6.0.8. Uses
// argsOnly locals so no body-local ordinals are involved.
@Mixin(value = HarvesterRenderer.class, remap = false)
public class HarvesterRendererMixin {

    @WrapOperation(method = "renderSafe(Lcom/simibubi/create/content/contraptions/actors/harvester/HarvesterBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/contraptions/actors/harvester/HarvesterRenderer;transform(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Direction;Lnet/createmod/catnip/render/SuperByteBuffer;FLnet/minecraft/world/phys/Vec3;)V"))
    public void sable$smoothSpeed(final Level world, final Direction facing, final SuperByteBuffer superBuffer, final float speed, final Vec3 pivot, final Operation<Void> original, @Local(argsOnly = true) final HarvesterBlockEntity be, @Local(argsOnly = true) final float pt) {
        if (be.getAnimatedSpeed() != 0) {
            original.call(world, facing, superBuffer, speed, pivot);
        } else { // use our own transformation
            final float originOffset = 1.0f / 16.0f;
            final Vec3 rotOffset = new Vec3(0, pivot.y * originOffset, pivot.z * originOffset);

            superBuffer.rotateCentered(AngleHelper.rad(AngleHelper.horizontalAngle(facing)), Direction.UP)
                    .translate(rotOffset.x, rotOffset.y, rotOffset.z)
                    .rotate(AngleHelper.rad(-((HarvesterLerpedSpeed) be).sable$getLerpedFloat().getValue(pt)), Direction.WEST)
                    .translate(-rotOffset.x, -rotOffset.y, -rotOffset.z);
        }
    }
}

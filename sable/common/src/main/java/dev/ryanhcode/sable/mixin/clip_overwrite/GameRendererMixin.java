package dev.ryanhcode.sable.mixin.clip_overwrite;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.LevelPoseProviderExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Changes the block picking distance check to take into account sublevels.
 *
 * <p>1.20.1 ADAPTATION: vanilla 1.20.1 has no {@code filterHitResult} and no
 * {@code pick(Entity,double,double,float)} split — both were introduced in 1.20.2+/
 * the reach-attribute refactor that the 1.21 original targets. In 1.20.1 the block-
 * and entity-distance filtering, plus the eye-position origin, are all inlined in
 * {@code GameRenderer.pick(float)}. So every redirect that the 1.21 original placed on
 * {@code filterHitResult}/{@code pick(Entity,DDF)} is retargeted here onto
 * {@code pick(float)}:
 * <ul>
 *   <li>both {@code Vec3.distanceToSqr(Vec3)} calls (block-hit + entity-hit filter) ->
 *       {@code distanceSquaredWithSubLevels}</li>
 *   <li>{@code Entity.getEyePosition(float)} (the pick origin) ->
 *       {@code getEyePositionInterpolated}</li>
 * </ul>
 * The {@code @WrapOperation} on {@code renderLevel}'s call to {@code pick(float)} is
 * unchanged (the method still exists with that exact signature on 1.20.1).</p>
 */
@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Redirect(
            method = "pick(F)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D")
    )
    private double sable$distanceToSqr(final Vec3 instance, final Vec3 other) {
        return Sable.HELPER.distanceSquaredWithSubLevels(this.minecraft.level, instance, other);
    }

    @Redirect(
            method = "pick(F)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyePosition(F)Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 sable$getEyePosition(final Entity instance, final float partialTicks) {
        return Sable.HELPER.getEyePositionInterpolated(instance, partialTicks);
    }

    @WrapOperation(
            method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;pick(F)V")
    )
    private void sable$renderLevel(final GameRenderer instance, final float f, final Operation<Void> original) {
        final LevelPoseProviderExtension extension = ((LevelPoseProviderExtension) this.minecraft.level);

        extension.sable$pushPoseSupplier((subLevel) -> ((ClientSubLevel) subLevel).renderPose(f));
        original.call(instance, f);
        extension.sable$popPoseSupplier();
    }

}

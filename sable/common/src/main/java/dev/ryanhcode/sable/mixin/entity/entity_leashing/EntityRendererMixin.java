package dev.ryanhcode.sable.mixin.entity.entity_leashing;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// 1.20.1 backport note: On 1.21 upstream this targeted EntityRenderer.renderLeash. In 1.20.1
// renderLeash still lives on MobRenderer (descriptor:
// (Lnet/minecraft/world/entity/Mob;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/Entity;)V ),
// so the mixin is retargeted to MobRenderer. The leashed entity (arg 0) is typed Mob here
// (not Entity), so the @Local captures type Mob.
@Mixin(MobRenderer.class)
public class EntityRendererMixin {

    @Redirect(method = "renderLeash", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getRopeHoldPosition(F)Lnet/minecraft/world/phys/Vec3;"), require = 1)
    private Vec3 sable$getRopeHoldPosition(final Entity instance, final float f, @Local(argsOnly = true, ordinal = 0) final Mob leashedEntity){
        final ActiveSableCompanion helper = Sable.HELPER;
        final SubLevel leashedSubLevel = helper.getContaining(leashedEntity);

        final Vector3d ropeHoldPosition = JOMLConversion.toJOML(instance.getRopeHoldPosition(f));
        final SubLevel holdingSubLevel = helper.getContaining(leashedEntity.level(), ropeHoldPosition);

        if (holdingSubLevel != null) {
            holdingSubLevel.logicalPose().transformPosition(ropeHoldPosition);
        }

        if (leashedSubLevel != null) {
            leashedSubLevel.logicalPose().transformPositionInverse(ropeHoldPosition);
        }

        return JOMLConversion.toMojang(ropeHoldPosition);
    }

    // Leash-holder eye position (offset 267 in vanilla, invokevirtual Entity.getEyePosition).
    @Redirect(method = "renderLeash", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyePosition(F)Lnet/minecraft/world/phys/Vec3;"), require = 1)
    private Vec3 sable$getEyePosition(final Entity instance, final float f, @Local(argsOnly = true, ordinal = 0) final Mob leashedEntity){
        return sable$transformEyePosition(instance, f, leashedEntity);
    }

    // Leashed-mob eye position (offset 256 in vanilla, invokevirtual Mob.getEyePosition).
    // On 1.21 both eye-position calls erased to Entity.getEyePosition and a single @Redirect
    // matched both; on 1.20.1 the leashed entity is a Mob, so this call has owner Mob and needs
    // its own @Redirect to keep the lighting-sample transform consistent for both leash endpoints.
    @Redirect(method = "renderLeash", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;getEyePosition(F)Lnet/minecraft/world/phys/Vec3;"), require = 1)
    private Vec3 sable$getEyePositionMob(final Mob instance, final float f, @Local(argsOnly = true, ordinal = 0) final Mob leashedEntity){
        return sable$transformEyePosition(instance, f, leashedEntity);
    }

    private static Vec3 sable$transformEyePosition(final Entity instance, final float f, final Mob leashedEntity){
        final ActiveSableCompanion helper = Sable.HELPER;
        final SubLevel leashedSubLevel = helper.getContaining(leashedEntity);

        final Vector3d eyePosition = JOMLConversion.toJOML(instance.getEyePosition(f));
        final SubLevel holdingSubLevel = helper.getContaining(leashedEntity.level(), eyePosition);

        if (holdingSubLevel != null) {
            holdingSubLevel.logicalPose().transformPosition(eyePosition);
        }

        if (leashedSubLevel != null) {
            leashedSubLevel.logicalPose().transformPositionInverse(eyePosition);
        }

        return JOMLConversion.toMojang(eyePosition);
    }
}

package dev.ryanhcode.sable.forge.mixin.compatibility.create.belt;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltRenderer;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Make upright items face the camera properly on belts
 */
@Mixin(value = BeltRenderer.class, remap = false)
public class BeltRendererMixin {

    // 1.20.1 (create 6.0.8): upstream targeted Camera.getPosition(); 6.0.8's renderItem instead
    // uses `mc.cameraEntity.position()` for the upright-item yaw — retargeted to the single
    // Entity.position() (m_20182_) call in renderItem, same view-position quantity.
    @ModifyExpressionValue(method = "renderItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;position()Lnet/minecraft/world/phys/Vec3;", remap = true))
    private Vec3 sable$renderViewEntityPosition(final Vec3 original, @Local(argsOnly = true) final BeltBlockEntity be) {
        final ClientSubLevel subLevel = Sable.HELPER.getContainingClient(be);
        if (subLevel != null) {
            return subLevel.renderPose().transformPositionInverse(original);
        } else {
            return original;
        }
    }
}

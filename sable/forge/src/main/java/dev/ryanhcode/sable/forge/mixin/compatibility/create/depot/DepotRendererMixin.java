package dev.ryanhcode.sable.forge.mixin.compatibility.create.depot;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.depot.DepotRenderer;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 1.20.1: create 6.0.8's DepotRenderer#renderItem billboards against
// Minecraft.getInstance().cameraEntity.position() (the 6.0.10 Camera#getPosition() call does not
// exist here), so the expression to correct is Entity#position().
@Mixin(value = DepotRenderer.class, remap = false)
public class DepotRendererMixin {

    @ModifyExpressionValue(method = "renderItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;position()Lnet/minecraft/world/phys/Vec3;", remap = true))
    private static Vec3 sable$renderViewEntityPosition(final Vec3 original, @Local(argsOnly = true) final Vec3 position) {
        final ClientSubLevel subLevel = Sable.HELPER.getContainingClient(position);
        if (subLevel != null) {
            return subLevel.renderPose().transformPositionInverse(original);
        } else {
            return original;
        }
    }
}

package dev.ryanhcode.sable.forge.mixin.compatibility.create.render_fixes;

import com.simibubi.create.content.kinetics.belt.BeltRenderer;
import dev.ryanhcode.sable.Sable;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = BeltRenderer.class, remap = false)
public class BeltRendererMixin {

    // 1.20.1 (create 6.0.8): renderItem's item LOD check is `mc.player.getEyePosition(1.0F).distanceTo(itemPos) < 16`
    // — same Vec3.distanceTo call site as upstream, verified in create-1.20.1-6.0.8-289.
    @Redirect(method = "renderItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceTo(Lnet/minecraft/world/phys/Vec3;)D", remap = true))
    public double sable$projectDistanceTo(final Vec3 eyePos, final Vec3 itemPos) {
        return Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(Minecraft.getInstance().level, eyePos, itemPos));
    }
}

package dev.ryanhcode.sable.forge.mixin.compatibility.create.render_fixes;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.util.SublevelRenderOffsetHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// 1.20.1: catnip lives inside Ponder 1.0.91; class + first PoseStack.translate(DDD) call verified
// (translate #0 is the camera-relative `pos - camera` translate, same as upstream).
@Mixin(targets = "net.createmod.catnip.ghostblock.GhostBlockRenderer$TransparentGhostBlockRenderer", remap = false)
public abstract class GhostBlockValueBoxMixin {

    // Additional pose stack has already been pushed by here
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V", ordinal = 0, remap = true))
    public void sable$translate(final PoseStack ms, final double pX, final double pY, final double pZ) {
        final Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();

        final Vec3 center = new Vec3(pX + camera.x, pY + camera.y, pZ + camera.z);
        SublevelRenderOffsetHelper.posePlotToProjected(Sable.HELPER.getContainingClient(center), ms);

        final Vec3 translation = SublevelRenderOffsetHelper.translation(center);

        ms.translate(pX - translation.x, pY - translation.y, pZ - translation.z);
    }
}

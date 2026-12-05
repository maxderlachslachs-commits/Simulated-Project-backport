package dev.ryanhcode.sable.forge.mixin.compatibility.create.render_fixes;

import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.ryanhcode.sable.Sable;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// 1.20.1 (create 6.0.8): shouldCullItem(Vec3, Level) — extra Level param vs upstream, but the
// single Vec3 arg is still unambiguous for argsOnly @ModifyVariable.
@Mixin(value = SafeBlockEntityRenderer.class, remap = false)
public class SafeBlockEntityRendererMixin {

    @ModifyVariable(method = "shouldCullItem", at = @At("HEAD"), argsOnly = true)
    public Vec3 sable$projectItemPos(final Vec3 itemPos) {
        return Sable.HELPER.projectOutOfSubLevel(Minecraft.getInstance().level, itemPos);
    }
}

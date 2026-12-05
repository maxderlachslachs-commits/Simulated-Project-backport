package dev.ryanhcode.sable.forge.mixin.compatibility.create.schematics;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.schematics.client.tools.DeployTool;
import com.simibubi.create.content.schematics.client.tools.SchematicToolBase;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.forge.mixinhelper.compatibility.create.renderers.AABBOutlineRenderingOptions;
import dev.ryanhcode.sable.util.SublevelRenderOffsetHelper;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Renders the deploy-tool ghost / outline at the sub-level's rendered pose when the target block is
 * on a ship.
 */
// 1.20.1: PoseStack#translate(DDD)V -> SRG m_85837_ (mod-owned call site inside a remap = false mixin).
@Mixin(value = DeployTool.class, remap = false)
public abstract class DeployToolMixin extends SchematicToolBase {

    @WrapOperation(method = "renderTool", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;m_85837_(DDD)V"))
    public void sable$manualTransformBB(final PoseStack instance, final double x, final double y, final double z, final Operation<Void> original) {
        SublevelRenderOffsetHelper.posePlotToProjected(Sable.HELPER.getContainingClient(this.selectedPos), instance);
        final Vec3 trans = SublevelRenderOffsetHelper.translation(this.selectedPos.getCenter());

        original.call(instance, x - trans.x, y - trans.y, z - trans.z);
        ((AABBOutlineRenderingOptions) this.schematicHandler.getOutline()).sable$shouldTransform(false);
    }
}

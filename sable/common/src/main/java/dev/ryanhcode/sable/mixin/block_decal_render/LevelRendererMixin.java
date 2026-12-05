package dev.ryanhcode.sable.mixin.block_decal_render;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Changes the distance block damage is rendered from, and transforms block damage rendering for sublevels.
 *
 * <p>1.20.1 backport notes:
 * <ul>
 *     <li>renderLevel signature adapted: on 1.20.1 the {@link PoseStack} is the first parameter
 *     (no DeltaTracker, single projection Matrix4f), so the upstream {@code @Local PoseStack}
 *     capture is replaced by the parameter itself.</li>
 *     <li>Unlike 1.21.1 (where the refactored renderLevel contains a single
 *     {@code PoseStack.last()} call), 1.20.1's renderLevel calls it six times (frustum setup,
 *     chunk layers, block-entity crumbling overlay, destruction-progress loop, clouds). The
 *     injection is therefore anchored with a slice starting at {@code BlockPos.of(J)} — unique in
 *     renderLevel, start of the destruction-progress loop — and targets the first {@code last()}
 *     after it, i.e. the exact point between the vanilla pushPose+translate and the
 *     SheetedDecalTextureGenerator pose capture (javap-verified, bci 1802).</li>
 *     <li>The upstream {@code @Unique} orientation-storage field was dropped: Mixin does not merge
 *     field initializers, so it would be null at runtime (known project pitfall). Block damage
 *     renders rarely enough that a local allocation is fine.</li>
 * </ul>
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Shadow
    @Nullable
    private ClientLevel level;

    @Inject(
            method = "renderLevel",
            slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;of(J)Lnet/minecraft/core/BlockPos;")),
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;last()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;", ordinal = 0),
            require = 1
    )
    private void sable$preRenderBlockDamage(final PoseStack poseStack, final float partialTick, final long finishNanoTime, final boolean renderBlockOutline, final Camera camera, final GameRenderer gameRenderer, final LightTexture lightTexture, final Matrix4f projectionMatrix, final CallbackInfo ci, @Local(ordinal = 0) final BlockPos pos) {

        final Vec3 plotPos = new Vec3(pos.getX(), pos.getY(), pos.getZ());
        final ClientSubLevel subLevel = (ClientSubLevel) Sable.HELPER.getContaining(this.level, plotPos);

        if (subLevel == null) {
            return;
        }

        final Pose3dc renderPose = subLevel.renderPose();
        final Vec3 cameraPos = camera.getPosition();
        final Vec3 projectedPos = renderPose.transformPosition(plotPos);

        poseStack.popPose();
        poseStack.pushPose();

        poseStack.translate(projectedPos.x - cameraPos.x, projectedPos.y - cameraPos.y, projectedPos.z - cameraPos.z);
        poseStack.mulPose(new Quaternionf(renderPose.orientation()));
    }

    @ModifyConstant(method = "renderLevel", constant = @Constant(doubleValue = 1024.0, ordinal = 0), require = 1)
    private double sable$blockDamageDistance(final double originalBlockDamageDistanceConstant) {
        return Double.MAX_VALUE;
    }
}

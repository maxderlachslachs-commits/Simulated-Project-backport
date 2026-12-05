package dev.simulated_team.simulated.content.blocks.lasers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.util.SableDistUtil;
import dev.simulated_team.simulated.index.SimRenderTypes;
import net.createmod.catnip.data.Couple;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
// 1.20.1: LightTexture/OverlayTexture imports dropped -- SimRenderTypes.laser() is POSITION_TEX_COLOR
// and carries no UV1/UV2 elements, so the light/overlay writes were removed from the vertex chain.
import net.minecraft.core.Direction;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;

public abstract class AbstractLaserRenderer<T extends AbstractLaserBlockEntity> extends SmartBlockEntityRenderer<T> {
    public AbstractLaserRenderer(final BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(final T blockEntity, final float partialTicks, final PoseStack pose, final MultiBufferSource buffer, final int light, final int overlay) {
        super.renderSafe(blockEntity, partialTicks, pose, buffer, light, overlay);

        final LaserBehaviour laser = blockEntity.getAllBehaviours().stream().filter(behaviour -> behaviour instanceof LaserBehaviour).map(behaviour -> (LaserBehaviour) behaviour).findFirst().orElse(null);

        if (laser != null && laser.shouldCast()) {
            final Vector4f colors = this.getColors(blockEntity, partialTicks);

            if (colors.w > 0) { // alpha > 0
                pose.pushPose();

                this.transformPose(blockEntity, laser, pose);
                final float distance = this.getLaserLength(laser);
                this.createLaser(colors, pose, buffer, laser.getRange(), distance );

                pose.popPose();
            }
        }
    }

    public abstract Vector4f getColors(T blockEntity, float partialTicks);

    public float getLaserLength(final LaserBehaviour laser) {
        float laserRange = laser.getRange();

        final HitResult hr = this.getRenderedHitResult(laser);
        final Couple<Vec3> positions = laser.getLaserPositions().get();
        if (hr != null && !hr.getType().equals(HitResult.Type.MISS)) {
            Vec3 hitPos = hr.getLocation();
            if (laser.getVirtualHitPos() != Vec3.ZERO) {
                hitPos = laser.getVirtualHitPos();
            }

            laserRange = (float) Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(SableDistUtil.getClientLevel(), positions.getFirst(), hitPos)) - 0.1f;
        } else if (laser.getVirtualHitPos() != Vec3.ZERO) {
            final Vec3 hitPos = laser.getVirtualHitPos();

            laserRange = (float) Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(SableDistUtil.getClientLevel(), positions.getFirst(), hitPos)) - 0.1f;
        }

        return laserRange;
    }

    public abstract float getLaserScale(final LaserBehaviour laser);

    public HitResult getRenderedHitResult(final LaserBehaviour laser) {
        return laser.getClosestHitResult();
    }

    protected void transformPose(final T blockEntity, final LaserBehaviour laser, final PoseStack pose) {
        final Direction facing = blockEntity.getDirection();

        pose.translate(0.5, 0.5, 0.5);

        TransformStack.of(pose)
                .rotate(facing.getRotation())
                .rotateXDegrees(-90)
                .translate(0, 0, 0.5 - 0.0625);

        final float scale = this.getLaserScale(laser);
        pose.scale(scale, scale, 1);

        pose.translate(-0.5, -0.5, 0.0);
    }

    protected void createLaser(final Vector4f color, final PoseStack pose, final MultiBufferSource buffer, final float maxLength, final float length) {
        final VertexConsumer builder;
        if (buffer instanceof final SuperRenderTypeBuffer superRenderTypeBuffer) {
            builder = superRenderTypeBuffer.getLateBuffer(SimRenderTypes.laser());
        } else {
            builder = buffer.getBuffer(SimRenderTypes.laser());
        }

        final float lengthFrac = length / maxLength;
        final float offset = lengthFrac / 10;
        final float endU = 1f + 1f / length; // frag shader uses v > 1 to taper off

        final float red = color.x();
        final float blue = color.y();
        final float green = color.z();
        final float alpha = color.w();
        final float endAlpha = alpha * (1 - lengthFrac);
        pose.pushPose();
        final Quaternionf rotationQuat = Axis.ZN.rotationDegrees(90);

        for (int i = 0; i < 4; i++) {
            final Matrix4f matrix = pose.last().pose();

            // 1.20.1: addVertex/setColor/... -> vertex/uv/color/endVertex, and the chain MUST match
            // SimRenderTypes.laser()'s format element-for-element and in element ORDER.
            // laser() is DefaultVertexFormat.POSITION_TEX_COLOR (Position, UV0, Color) -- it has no
            // UV1/UV2/Normal. On 1.21 VertexConsumer#setLight/setOverlay/setNormal silently no-op for
            // absent elements and order does not matter; on 1.20.1 BufferVertexConsumer no-ops any call
            // whose CURRENT element does not match (javap-verified: color/uv/uvShort/normal all
            // `return this` on a usage mismatch) WITHOUT advancing the cursor, so the upstream
            // color-before-uv + overlay/light/normal chain left Color unwritten and
            // BufferBuilder#endVertex threw "Not filled all elements of the vertex" -> every laser
            // render blew up mid-quad. Emit exactly Position -> UV0 -> Color.
            builder.vertex(matrix, 0, 0f, 0).uv(0, endU).color(red, green, blue, alpha).endVertex();
            builder.vertex(matrix, 1, 0f, 0).uv(0, endU).color(red, green, blue, alpha).endVertex();
            // offset makes the end of the laser spread out, helping reduce z-fighting
            builder.vertex(matrix, 1 + offset, -offset, length + 0.5f).uv(endU, endU).color(red, green, blue, endAlpha).endVertex();
            builder.vertex(matrix, -offset, -offset, length + 0.5f).uv(endU, endU).color(red, green, blue, endAlpha).endVertex();

            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(rotationQuat);
            pose.translate(-0.5, -0.5, -0.5);
        }
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(final @NotNull T blockEntity) {
        // 1.20.1: same double-render ghost fix as the rope holders — on a sub-level the live plot-chunk
        // BE pass already draws this BE precisely; keeping it out of globalBlockEntities avoids the
        // float32-residual duplicate at plot coords. World-side offscreen rendering preserved.
        return dev.ryanhcode.sable.Sable.HELPER.getContaining(blockEntity) == null;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}

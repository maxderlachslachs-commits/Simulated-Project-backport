package dev.ryanhcode.sable.render.dynamic_shade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.model.BakedQuad;

/**
 * Wraps the mesh-baking {@link VertexConsumer} so that unshaded quads (quads whose model disables shade,
 * {@code !quad.isShade()}) emit a normal pointing straight up {@code (0, 1, 0)}. Those quads would otherwise
 * carry an arbitrary face normal and the custom {@code sable_chunk_*} shader would darken them; forcing the
 * normal up makes them render at full directional brightness, matching upstream Sable.
 *
 * <p>1.20.1 port of {@code dev.ryanhcode.sable.render.dynamic_shade.SubLevelVertexConsumer}. Differences from
 * the 1.21 original: 1.20.1's {@link VertexConsumer} uses {@code vertex/color/uv/overlayCoords/uv2/normal}
 * (not the 1.21 {@code addVertex/setColor/setUv/setUv1/setUv2/setNormal}), requires {@code endVertex},
 * {@code defaultColor} and {@code unsetDefaultColor}, and its {@code putBulkData} has no trailing alpha float.
 * We override {@code putBulkData} to call the interface default impl (via {@code VertexConsumer.super}), which
 * routes every vertex through {@code this.normal(...)}, so the {@code verticalNormal} substitution is honored.
 * Calling {@code delegate.putBulkData(...)} directly would hit {@code BufferBuilder}'s optimized override and
 * bypass {@code normal()}.</p>
 */
public class SubLevelVertexConsumer implements VertexConsumer {

    private final VertexConsumer delegate;
    private boolean verticalNormal;

    public SubLevelVertexConsumer(final VertexConsumer delegate) {
        this.delegate = delegate;
    }

    @Override
    public VertexConsumer vertex(final double x, final double y, final double z) {
        this.delegate.vertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer color(final int r, final int g, final int b, final int a) {
        this.delegate.color(r, g, b, a);
        return this;
    }

    @Override
    public VertexConsumer uv(final float u, final float v) {
        this.delegate.uv(u, v);
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(final int u, final int v) {
        this.delegate.overlayCoords(u, v);
        return this;
    }

    @Override
    public VertexConsumer uv2(final int u, final int v) {
        this.delegate.uv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer normal(final float x, final float y, final float z) {
        if (this.verticalNormal) {
            this.delegate.normal(0.0F, 1.0F, 0.0F);
        } else {
            this.delegate.normal(x, y, z);
        }
        return this;
    }

    @Override
    public void endVertex() {
        this.delegate.endVertex();
    }

    @Override
    public void defaultColor(final int r, final int g, final int b, final int a) {
        this.delegate.defaultColor(r, g, b, a);
    }

    @Override
    public void unsetDefaultColor() {
        this.delegate.unsetDefaultColor();
    }

    @Override
    public void putBulkData(final PoseStack.Pose pose, final BakedQuad quad, final float[] brightness,
                            final float r, final float g, final float b, final int[] lightmap,
                            final int packedOverlay, final boolean applyLighting) {
        this.verticalNormal = !quad.isShade();
        // Interface default impl routes each vertex through this.vertex(...) -> this.normal(...), so our
        // vertical-normal substitution above is applied. Do NOT delegate directly to the BufferBuilder.
        VertexConsumer.super.putBulkData(pose, quad, brightness, r, g, b, lightmap, packedOverlay, applyLighting);
        this.verticalNormal = false;
    }
}

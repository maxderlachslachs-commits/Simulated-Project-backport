package foundry.veil.api.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Quaternionfc;

/**
 * Minimal backport shim for Veil's {@code MatrixStack} abstraction.
 *
 * <p>Only the members the Aeronautics render-stage handlers call are mirrored. On 1.20.1 the shim's
 * render-stage events never fire (see {@code VeilEventPlatform}), so no implementation is shipped;
 * this interface exists so handler signatures compile. {@code pose()} intentionally returns the
 * vanilla {@link PoseStack.Pose} (the 1.21 original returns Veil's own pose type).</p>
 */
public interface MatrixStack {

    void matrixPush();

    void matrixPop();

    void translate(double x, double y, double z);

    void rotate(Quaternionfc rotation);

    PoseStack.Pose pose();

    /**
     * @return a vanilla {@link PoseStack} view of this stack
     */
    PoseStack toPoseStack();

    /**
     * Wraps a vanilla {@link PoseStack} as a {@link MatrixStack}. Used by the render-stage event
     * bridge ({@code VeilEventPlatform#fireRenderLevelStage}) so 1.20.1 handlers receive a working
     * stack instead of the previously-dormant interface.
     */
    static MatrixStack of(final PoseStack poseStack) {
        return new MatrixStack() {
            @Override
            public void matrixPush() {
                poseStack.pushPose();
            }

            @Override
            public void matrixPop() {
                poseStack.popPose();
            }

            @Override
            public void translate(final double x, final double y, final double z) {
                poseStack.translate(x, y, z);
            }

            @Override
            public void rotate(final Quaternionfc rotation) {
                poseStack.mulPose(new org.joml.Quaternionf(rotation));
            }

            @Override
            public PoseStack.Pose pose() {
                return poseStack.last();
            }

            @Override
            public PoseStack toPoseStack() {
                return poseStack;
            }
        };
    }
}

package dev.ryanhcode.sable.mixin.sublevel_render.block_entity_render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.mixinhelpers.sublevel_render.vanilla.VanillaSubLevelBlockEntityRenderer;
import dev.ryanhcode.sable.mixinterface.BlockEntityRenderDispatcherExtension;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.dispatcher.SubLevelRenderDispatcher;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3dc;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.SortedSet;

/**
 * Renders sub-level block entities (chests, Create kinetics, etc.) — this is what makes them appear AND animate
 * on a sub-level. Backport of upstream {@code sublevel_render.block_entity_render.LevelRendererMixin}.
 *
 * <p>1.21 → 1.20.1 changes: {@code renderLevel(DeltaTracker, ...)} becomes
 * {@code renderLevel(PoseStack, float partialTick, long, boolean, Camera, GameRenderer, LightTexture, Matrix4f)},
 * so the partial-tick comes straight from the {@code float} argument (no {@code DeltaTracker}); the container is
 * fetched via {@link SubLevelContainerHolder} instead of {@code SubLevelContainer.getContainer}. Injection points
 * (the {@code globalBlockEntities} field access, the ordinal-1 {@code BlockEntityRenderDispatcher#render} call)
 * are structurally identical on 1.20.1.</p>
 */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin {

    @Shadow
    @Nullable
    private ClientLevel level;

    @Shadow
    @Final
    private BlockEntityRenderDispatcher blockEntityRenderDispatcher;

    @Shadow
    @Final
    private Long2ObjectMap<SortedSet<BlockDestructionProgress>> destructionProgress;

    // Vanilla's per-frame culling frustum, set in setupRender. Sub-level block entities are drawn from the live
    // chunk maps rather than from in-frustum sections, so the dispatcher needs this to cull them itself.
    @Shadow
    private net.minecraft.client.renderer.culling.Frustum cullingFrustum;

    @Unique
    private VanillaSubLevelBlockEntityRenderer sable$subLevelBlockEntityRenderer;

    @Inject(method = "<init>", at = @At("TAIL"))
    public void sable$init(final Minecraft minecraft, final EntityRenderDispatcher entityRenderDispatcher, final BlockEntityRenderDispatcher blockEntityRenderDispatcher, final RenderBuffers renderBuffers, final CallbackInfo ci) {
        this.sable$subLevelBlockEntityRenderer = new VanillaSubLevelBlockEntityRenderer(blockEntityRenderDispatcher, renderBuffers, this.destructionProgress);
    }

    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V", ordinal = 1))
    public <E extends BlockEntity> void sable$renderBlockEntities(final BlockEntityRenderDispatcher instance, final E blockEntity, final float pt, final PoseStack poseStack, final MultiBufferSource multiBufferSource, final Operation<Void> original, @Local(argsOnly = true) final Camera camera) {
        final ClientSubLevel subLevel = Sable.HELPER.getContainingClient(blockEntity);
        if (subLevel == null) {
            // 1.20.1: a shouldRenderOffScreen (global) BE whose chunk lies INSIDE the plot grid but whose
            // sub-level lookup failed would render UNTRANSFORMED at ~20.48M coords -> screen-covering degenerate
            // planes. Never let that draw: skip instead of falling through to the untransformed vanilla render.
            // World BEs (outside plot bounds) render vanilla as before.
            final SubLevelContainerHolder holder = (SubLevelContainerHolder) blockEntity.getLevel();
            if (holder != null && holder.sable$getPlotContainer() != null
                    && holder.sable$getPlotContainer().inBounds(blockEntity.getBlockPos())) {
                return;
            }
            original.call(instance, blockEntity, pt, poseStack, multiBufferSource);
            return;
        }

        // 1.20.1 backport guard ((re)assembly seam): a plot BE belonging to a sub-level that has not received
        // all its initial data yet (or has no render data) must not draw — its pose/render data is incomplete.
        if (!subLevel.isFinalized() || subLevel.getRenderData() == null) {
            return;
        }

        final BlockEntityRenderDispatcherExtension extension = (BlockEntityRenderDispatcherExtension) this.blockEntityRenderDispatcher;
        final Vec3 cameraPosition = camera.getPosition();
        final BlockPos blockPos = blockEntity.getBlockPos();

        poseStack.pushPose();
        poseStack.translate(-(blockPos.getX() - cameraPosition.x()), -(blockPos.getY() - cameraPosition.y()), -(blockPos.getZ() - cameraPosition.z())); //undo translation

        final Vector3f sableCameraPosition = new Vector3f();
        final SubLevelRenderData subLevelRenderData = subLevel.getRenderData();

        final Vector3dc invChunkOffset = subLevel.renderPose().rotationPoint();
        final Matrix4f transformation = subLevelRenderData.getTransformation(cameraPosition.x, cameraPosition.y, cameraPosition.z);

        transformation.invert(new Matrix4f()).transformPosition(sableCameraPosition.zero());
        extension.sable$setCameraPosition(new Vec3(sableCameraPosition.x + invChunkOffset.x(), sableCameraPosition.y + invChunkOffset.y(), sableCameraPosition.z + invChunkOffset.z()));

        // 1.20.1 has no PoseStack#mulPose(Matrix4f); multiply the top pose matrix directly and COMPOSE the
        // normal matrix (upstream mulPose(Matrix4f) multiplies both). The previous code stored the transform's
        // normal INTO the top normal matrix, wiping the camera rotation baked into it -> sub-level global BEs
        // (lasers, rope winches, ...) were lit/oriented against a camera-less normal basis. Same pattern as
        // VanillaSubLevelRenderDispatcher#renderBlockEntities.
        poseStack.last().pose().mul(transformation);
        poseStack.last().normal().mul(transformation.normal(new org.joml.Matrix3f()));
        this.sable$subLevelBlockEntityRenderer.renderSingleBE(blockEntity, poseStack, pt, invChunkOffset.x(), invChunkOffset.y(), invChunkOffset.z());

        poseStack.popPose();
        extension.sable$setCameraPosition(null);
    }

    @Inject(method = "renderLevel", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/LevelRenderer;globalBlockEntities:Ljava/util/Set;", shift = At.Shift.BEFORE, ordinal = 0))
    public void sable$preRenderBEs(final PoseStack poseStack, final float partialTick, final long finishNanoTime, final boolean renderBlockOutline, final Camera camera, final GameRenderer gameRenderer, final LightTexture lightTexture, final Matrix4f projectionMatrix, final CallbackInfo ci) {
        if (this.level == null) {
            return;
        }

        final SubLevelContainerHolder holder = (SubLevelContainerHolder) this.level;
        final ClientSubLevelContainer container = (ClientSubLevelContainer) holder.sable$getPlotContainer();
        if (container == null) {
            return;
        }

        // 1.20.1 backport guard ((re)assembly seam): render only FINALIZED sub-levels with render data — a
        // freshly (re)assembled contraption syncs across several frames; drawing it mid-sync renders
        // invalid/partial data (see sublevel_render.LevelRendererMixin#sable$onlyFinalized).
        final java.util.List<ClientSubLevel> subLevels = new java.util.ArrayList<>();
        for (final ClientSubLevel subLevel : container.getAllSubLevels()) {
            if (subLevel.isFinalized() && subLevel.getRenderData() != null) {
                subLevels.add(subLevel);
            }
        }
        final Vec3 cameraPosition = camera.getPosition();
        // Pass the camera-rotated renderLevel poseStack: the sub-level transform must compose on top of the
        // view rotation, or BEs bake without it and render glued to the screen (see dispatcher comment).
        SubLevelRenderDispatcher.get().renderBlockEntities(subLevels, this.sable$subLevelBlockEntityRenderer, poseStack, cameraPosition.x, cameraPosition.y, cameraPosition.z, partialTick, this.cullingFrustum);

        // Flush the sub-level BE geometry NOW, while the depth-writing block-entity render state is still
        // active. PistonHeadRenderer pours block-model (solid/cutout/translucent) quads into the immediate
        // buffer source; if we let them leak into vanilla's later endBatch they draw with depth-test defeated
        // and the animating moving-piston block renders on top of everything. Immediate flush = depth-correct.
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
    }
}

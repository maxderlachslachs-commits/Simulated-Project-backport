package dev.simulated_team.simulated.util;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.mixinhelpers.sublevel_render.vanilla.VanillaSubLevelBlockEntityRenderer;
import dev.ryanhcode.sable.mixinterface.BlockEntityRenderDispatcherExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.simulated_team.simulated.mixin_interface.diagram.LightTextureExtension;
import dev.simulated_team.simulated.mixin_interface.diagram.VisualizationManagerExtension;
import foundry.veil.api.client.render.CameraMatrices;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import foundry.veil.impl.client.render.perspective.LevelPerspectiveCamera;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelDataManager;
import org.joml.*;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

public class SimpleSubLevelGroupRenderer {
    private static final LevelPerspectiveCamera CAMERA = new LevelPerspectiveCamera();
    private static final Matrix4f TRANSFORM = new Matrix4f();
    private static final Matrix4f BACKUP_PROJECTION = new Matrix4f();
    private static final CameraMatrices BACKUP_CAMERA_MATRICES = new CameraMatrices();
    private static final RandomSource RANDOM = RandomSource.create();
    public static boolean RENDERING_SIMPLE = false;

    /**
     * A sub-level whose plot blocks were gathered for direct diagram rendering, together with the
     * camera-relative transform of the sub-level and its rotation point (the plot-space origin the
     * transform is anchored on).
     */
    private record GatheredSubLevel(ClientSubLevel subLevel, Matrix4f transformation, Vector3d rotationPoint,
                                    List<GatheredBlock> blocks) {
    }

    /**
     * One non-air block of a plot, snapshotted with its Forge model data.
     */
    private record GatheredBlock(BlockPos pos, BlockState state, ModelData modelData) {
    }

    /**
     * @return the chain of sub-levels that should render with a given sub-level into a diagram
     */
    public static Collection<ClientSubLevel> getRenderedChain(final ClientSubLevel subLevel) {
        final ObjectOpenHashSet<ClientSubLevel> visited = new ObjectOpenHashSet<>();
        final ObjectOpenHashSet<ClientSubLevel> frontier = new ObjectOpenHashSet<>();

        frontier.add(subLevel);

        while (!frontier.isEmpty()) {
            final ClientSubLevel current = frontier.iterator().next();

            frontier.remove(current);
            visited.add(current);

            final Iterable<SubLevel> intersecting = Sable.HELPER.getAllIntersecting(current.getLevel(), new BoundingBox3d(current.boundingBox()));

            // Intersecting dependencies
            for (final SubLevel neighbor : intersecting) {
                final ClientSubLevel serverNeighbor = (ClientSubLevel) neighbor;

                if (!visited.contains(serverNeighbor)) {
                    frontier.add(serverNeighbor);
                }
            }
        }

        return visited;
    }

    public static void renderChain(final SubLevel subLevel, final AdvancedFbo fbo, final Matrix4f modelView, final Matrix4f projectionMat, final Vector3d cameraPosition, final Quaternionf orientation, final float partialTicks) {
        final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;
        final ClientLevel level = clientSubLevel.getLevel();
        final Collection<ClientSubLevel> subLevels = SimpleSubLevelGroupRenderer.getRenderedChain(clientSubLevel);

        renderGroup(level, subLevels, fbo, modelView, projectionMat, cameraPosition, orientation, partialTicks, true);
    }

    public static void renderGroup(final ClientLevel level, final Collection<ClientSubLevel> subLevels, final AdvancedFbo fbo, final Matrix4f modelView, final Matrix4f projectionMat, final Vector3d cameraPosition, final Quaternionf orientation, final float partialTicks, final boolean renderPlayers) {
        // 1.20.1: flush any pending batched GUI geometry to the MAIN target before touching the diagram
        // FBO. The caller (DiagramScreen.draw) has already bound + cleared the FBO by the time we run,
        // so flushing "for safety" while it is bound (the upstream order) dumps in-flight GUI quads into
        // the diagram texture and steals them from the actual screen.
        final MultiBufferSource.BufferSource bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();
        AdvancedFbo.unbind();
        bufferSource.endBatch();

        if (subLevels.isEmpty()) {
            return;
        }

        final Minecraft minecraft = Minecraft.getInstance();
        final GameRenderer gameRenderer = minecraft.gameRenderer;
        final LightTexture lightTexture = gameRenderer.lightTexture();
        final VanillaSubLevelBlockEntityRenderer beRenderer = new VanillaSubLevelBlockEntityRenderer(minecraft.getBlockEntityRenderDispatcher(), minecraft.renderBuffers(), new Long2ObjectOpenHashMap<>());

        CAMERA.setup(cameraPosition, null, minecraft.level, orientation, 0f);

        // 1.20.1: PoseStack has no mulPose(Matrix4f); use mulPoseMatrix.
        final PoseStack poseStack = new PoseStack();
        poseStack.mulPoseMatrix(TRANSFORM.set(modelView));
        poseStack.mulPose(CAMERA.rotation());

        BACKUP_PROJECTION.set(RenderSystem.getProjectionMatrix());
        gameRenderer.resetProjectionMatrix(TRANSFORM.set(projectionMat));

        final CameraMatrices matrices = VeilRenderSystem.renderer().getCameraMatrices();
        matrices.backup(BACKUP_CAMERA_MATRICES);

        // 1.20.1: run every bufferSource flush (block entities, entities) with an IDENTITY global
        // model-view. The backport's BE pipeline bakes the camera view rotation into the vertices
        // CPU-side through the pose stack we pass down (matching vanilla renderLevel, whose endBatch
        // also draws with an identity ModelViewMat). The upstream helper instead left the camera
        // rotation on the global stack because its 1.21 BE path baked only the sub-level transform;
        // keeping that here applied the camera rotation TWICE to every block entity in the diagram.
        final PoseStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushPose();
        modelViewStack.setIdentity();
        RenderSystem.applyModelViewMatrix();

        // 1.20.1: fog state in the GUI phase is whatever the last world pass left behind (can be dense
        // underwater/lava fog); force fog OFF around the paper-style hologram pass so a foggy frame
        // cannot tint or wash out the FBO, and restore afterwards.
        final float backupFogStart = RenderSystem.getShaderFogStart();
        final float backupFogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(Float.MAX_VALUE);
        RenderSystem.setShaderFogEnd(Float.MAX_VALUE);

        final AdvancedFbo drawFbo = VeilRenderSystem.renderer().getDynamicBufferManger().getDynamicFbo(fbo);
        drawFbo.bind(true);

        try {
            Lighting.setupNetherLevel(poseStack.last().pose());
            ((LightTextureExtension) lightTexture).simulated$makeDiagramLightTexture(0.65f);

            // 1.20.1: gather the plot blocks ONCE from the client plot chunks (proven functional path:
            // level.getBlockState at plot coordinates, exactly like the single-block sub-level renderer),
            // then draw them by direct immediate-mode tesselation per chunk layer. The upstream helper
            // re-drew the compiled world-pass chunk-section VBOs here (renderSectionLayer), but that path
            // depends on section compile state and world render state and produced no output in the
            // GUI-phase FBO context on 1.20.1. Direct re-tesselation is self-contained; the diagram's
            // 12 fps refresh keeps the cost acceptable.
            final List<GatheredSubLevel> gathered = gatherPlotBlocks(level, subLevels, cameraPosition);

            SimpleSubLevelGroupRenderer.RENDERING_SIMPLE = true;
            for (final RenderType layer : RenderType.chunkBufferLayers()) {
                renderPlotBlocksDirect(minecraft, level, gathered, layer, poseStack.last().pose(), projectionMat);
            }
            ((LightTextureExtension) lightTexture).simulated$makeDiagramLightTexture(1.0f);
            SimpleSubLevelGroupRenderer.RENDERING_SIMPLE = false;

            final VisualizationManager visualizationManager = VisualizationManager.get(level);

            if (visualizationManager instanceof final VisualizationManagerExtension extension) {
                extension.sable$setDrawingDiagram(true);
            }

            // 1.20.1: upstream (simulated/common/.../SimpleSubLevelGroupRenderer.java lines 155-188) runs a
            // SECOND block-entity pass here over VisualManagerExtension#sable$getBEEmbeddingInfo(...).
            // blockEntities(), because its normal pass (SubLevelRenderDispatcher#renderBlockEntities) walks
            // the compiled chunk-section lists that flywheel strips visualised BEs out of. That pass is
            // deliberately NOT ported: renderPlotBlockEntitiesDirect below enumerates block entities from
            // the plot sweep in gatherPlotBlocks (level.getBlockEntity per non-air position) and filters
            // nothing, so flywheel-visualised BEs are already drawn exactly once there. Re-adding the
            // embedded pass would draw every kinetic BE on a ship twice. The hooks themselves are real and
            // present (sable's BlockEntityStorageMixin / SubLevelEmbedding, flywheel-forge 1.0.5).

            // 1.20.1: enumerate block entities straight from the gathered plot blocks instead of the
            // compiled chunk sections (the dispatcher walks getCompiledChunk() lists, which belong to
            // the world pass); same pose composition + camera-position hack as the dispatcher.
            renderPlotBlockEntitiesDirect(level, gathered, beRenderer, poseStack, partialTicks);

            for (final ClientSubLevel entitySubLevel : subLevels) {
                final List<Entity> entities = level.getEntitiesOfClass(Entity.class, entitySubLevel.getPlot().getBoundingBox().toAABB().inflate(16.0));

                final PoseStack entityPoseStack = new PoseStack();
                entityPoseStack.pushPose();
                // 1.20.1: bake the camera rotation into the entity vertices too (the global model-view
                // is identity now); vanilla renderLevel passes its camera-rotated pose stack the same way.
                entityPoseStack.mulPoseMatrix(poseStack.last().pose());

                for (final Entity entity : entities) {
                    if (Sable.HELPER.getContaining(entity) != entitySubLevel && Sable.HELPER.getTrackingOrVehicleSubLevel(entity) != entitySubLevel) {
                        continue;
                    }

                    if (!renderPlayers && entity instanceof Player) {
                        continue;
                    }

                    // 1.20.1: LevelRenderer#renderEntity is private and there is no tick-rate
                    // manager; inline the vanilla position/rotation lerp + dispatcher call.
                    final double x = Mth.lerp(partialTicks, entity.xOld, entity.getX());
                    final double y = Mth.lerp(partialTicks, entity.yOld, entity.getY());
                    final double z = Mth.lerp(partialTicks, entity.zOld, entity.getZ());
                    final float yRot = Mth.lerp(partialTicks, entity.yRotO, entity.getYRot());
                    final EntityRenderDispatcher entityRenderDispatcher = minecraft.getEntityRenderDispatcher();
                    entityRenderDispatcher.render(entity, x - cameraPosition.x, y - cameraPosition.y, z - cameraPosition.z, yRot, partialTicks, entityPoseStack, bufferSource, entityRenderDispatcher.getPackedLightCoords(entity, partialTicks));
                }
                entityPoseStack.popPose();
            }

            if (visualizationManager instanceof final VisualizationManagerExtension extension) {
                extension.sable$setDrawingDiagram(false);
            }

            bufferSource.endBatch();
        } finally {
            RenderSystem.setShaderFogStart(backupFogStart);
            RenderSystem.setShaderFogEnd(backupFogEnd);

            if (level.effects().constantAmbientLight()) {
                Lighting.setupNetherLevel(poseStack.last().pose());
            } else {
                Lighting.setupLevel(poseStack.last().pose());
            }

            matrices.restore(BACKUP_CAMERA_MATRICES);

            modelViewStack.popPose();
            RenderSystem.applyModelViewMatrix();

            gameRenderer.resetProjectionMatrix(BACKUP_PROJECTION);
            AdvancedFbo.unbind();

            lightTexture.updateLightTexture(partialTicks);
        }
    }

    /**
     * Walks every sub-level's plot bounding box ONCE through the client plot container and snapshots all
     * non-air blocks together with the sub-level's camera-relative transform. The snapshot is shared by
     * the per-layer block passes and the block-entity pass, so the (potentially large) volume sweep and
     * chunk lookups do not repeat per render layer.
     */
    private static List<GatheredSubLevel> gatherPlotBlocks(final ClientLevel level, final Collection<ClientSubLevel> subLevels, final Vector3d cameraPosition) {
        final List<GatheredSubLevel> gathered = new ObjectArrayList<>();
        final ModelDataManager modelDataManager = level.getModelDataManager();
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (final ClientSubLevel sublevel : subLevels) {
            final BoundingBox3ic bounds = sublevel.getPlot().getBoundingBox();
            if (bounds == null || bounds.volume() <= 0) {
                continue;
            }

            final SubLevelRenderData data = sublevel.getRenderData();
            final Matrix4f transformation = data.getTransformation(cameraPosition.x, cameraPosition.y, cameraPosition.z, new Matrix4f());
            final Vector3d rotationPoint = new Vector3d(sublevel.renderPose().rotationPoint());

            final List<GatheredBlock> blocks = new ObjectArrayList<>();
            for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
                for (int y = bounds.minY(); y <= bounds.maxY(); y++) {
                    for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
                        cursor.set(x, y, z);
                        final BlockState state = level.getBlockState(cursor);
                        if (state.isAir()) {
                            continue;
                        }

                        // TODO 1.20.1 Veil-render deferred: fluids inside the plot are skipped — vanilla's
                        // LiquidBlockRenderer emits section-local coordinates and needs a transforming
                        // vertex consumer to composite here; blocks + block entities cover the hologram.
                        ModelData modelData = modelDataManager.getAt(cursor);
                        if (modelData == null) {
                            modelData = ModelData.EMPTY;
                        }
                        blocks.add(new GatheredBlock(cursor.immutable(), state, modelData));
                    }
                }
            }

            gathered.add(new GatheredSubLevel(sublevel, transformation, rotationPoint, blocks));
        }

        return gathered;
    }

    /**
     * Draws the gathered plot blocks of every sub-level for ONE chunk render layer by direct
     * tesselation, mirroring the proven single-block sub-level scheme on 1.20.1: vertices are baked in
     * camera-relative WORLD space (sub-level transform composed into the pose stack), the vanilla chunk
     * shader's MODEL_VIEW_MATRIX applies the camera rotation exactly once, and the buffer is submitted
     * with {@code BufferUploader.draw} between {@code setupRenderState()}/{@code clearRenderState()}.
     */
    private static void renderPlotBlocksDirect(final Minecraft minecraft, final ClientLevel level, final List<GatheredSubLevel> gathered, final RenderType layer, final Matrix4f cameraRotation, final Matrix4f projectionMat) {
        final BlockRenderDispatcher blockRenderer = minecraft.getBlockRenderer();

        final BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);

        final PoseStack blockPose = new PoseStack();
        final Matrix3f transformationNormal = new Matrix3f();

        for (final GatheredSubLevel entry : gathered) {
            if (entry.blocks().isEmpty()) {
                continue;
            }

            blockPose.pushPose();
            // 1.20.1: PoseStack has no mulPose(Matrix4f); multiply the top pose/normal directly.
            blockPose.last().pose().mul(entry.transformation());
            blockPose.last().normal().mul(entry.transformation().normal(transformationNormal));

            final Vector3d rotationPoint = entry.rotationPoint();

            for (final GatheredBlock block : entry.blocks()) {
                final BlockState state = block.state();
                if (state.getRenderShape() != RenderShape.MODEL) {
                    continue;
                }

                final BakedModel model = blockRenderer.getBlockModel(state);
                RANDOM.setSeed(state.getSeed(block.pos()));
                if (!model.getRenderTypes(state, RANDOM, block.modelData()).contains(layer)) {
                    continue;
                }

                blockPose.pushPose();
                // Plot-local base: world = pose.position + orientation * (plotPos - rotationPoint),
                // and the transformation already carries pose.position/orientation (camera-relative).
                blockPose.translate(block.pos().getX() - rotationPoint.x(), block.pos().getY() - rotationPoint.y(), block.pos().getZ() - rotationPoint.z());
                blockRenderer.renderBatched(state, block.pos(), level, blockPose, builder, true, RANDOM, block.modelData(), layer);
                blockPose.popPose();
            }

            blockPose.popPose();
        }

        // 1.20.1: nullable end (no MeshData / RenderType#draw on this version).
        final BufferBuilder.RenderedBuffer renderedBuffer = builder.endOrDiscardIfEmpty();
        if (renderedBuffer == null) {
            return;
        }

        layer.setupRenderState();
        final ShaderInstance shader = Objects.requireNonNull(RenderSystem.getShader(), "chunk shader");

        // 1.20.1: inlined "setDefaultUniforms" (ShaderInstance#setDefaultUniforms is 1.21+). The diagram
        // deliberately uses the plain vanilla chunk shader — upstream disabled sable's dynamic
        // directional shading for diagrams (RENDERING_SIMPLE), so flat baked shading is the correct look.
        if (shader.MODEL_VIEW_MATRIX != null) {
            shader.MODEL_VIEW_MATRIX.set(cameraRotation);
        }
        if (shader.PROJECTION_MATRIX != null) {
            shader.PROJECTION_MATRIX.set(projectionMat);
        }
        if (shader.COLOR_MODULATOR != null) {
            shader.COLOR_MODULATOR.set(1.0f, 1.0f, 1.0f, 1.0f);
        }
        if (shader.FOG_START != null) {
            // Fog is forced off for the hologram (see renderGroup); the RenderSystem values are already
            // overridden, but set the uniforms explicitly so the pass is deterministic.
            shader.FOG_START.set(Float.MAX_VALUE);
        }
        if (shader.FOG_END != null) {
            shader.FOG_END.set(Float.MAX_VALUE);
        }
        if (shader.FOG_COLOR != null) {
            final float[] fog = RenderSystem.getShaderFogColor();
            shader.FOG_COLOR.set(fog[0], fog[1], fog[2], fog[3]);
        }
        if (shader.FOG_SHAPE != null) {
            shader.FOG_SHAPE.set(RenderSystem.getShaderFogShape().getIndex());
        }
        if (shader.TEXTURE_MATRIX != null) {
            shader.TEXTURE_MATRIX.set(RenderSystem.getTextureMatrix());
        }
        if (shader.GAME_TIME != null) {
            shader.GAME_TIME.set(RenderSystem.getShaderGameTime());
        }
        if (shader.CHUNK_OFFSET != null) {
            shader.CHUNK_OFFSET.set(0.0f, 0.0f, 0.0f);
        }

        shader.apply();
        BufferUploader.draw(renderedBuffer);
        shader.clear();
        layer.clearRenderState();
    }

    /**
     * Renders the block entities of the gathered plot blocks through the vanilla dispatcher, composing
     * the sub-level transform ON TOP of the camera-rotated pose stack (the 1.20.1 BE contract: vertices
     * carry the full view transform, the flush draws with an identity ModelViewMat) and applying the
     * same camera-position hack the sable dispatcher uses so BE renderers see a sensible camera.
     */
    private static void renderPlotBlockEntitiesDirect(final ClientLevel level, final List<GatheredSubLevel> gathered, final VanillaSubLevelBlockEntityRenderer beRenderer, final PoseStack poseStack, final float partialTicks) {
        final Vector3f cameraLocal = new Vector3f();
        final Matrix4f transformationInverse = new Matrix4f();
        final Matrix3f transformationNormal = new Matrix3f();
        final BlockEntityRenderDispatcherExtension dispatcher = (BlockEntityRenderDispatcherExtension) beRenderer.getBlockEntityRenderDispatcher();

        for (final GatheredSubLevel entry : gathered) {
            final Matrix4f transformation = entry.transformation();
            final Vector3d rotationPoint = entry.rotationPoint();

            transformation.invert(transformationInverse).transformPosition(cameraLocal.zero());
            dispatcher.sable$setCameraPosition(new Vec3(cameraLocal.x + rotationPoint.x(), cameraLocal.y + rotationPoint.y(), cameraLocal.z + rotationPoint.z()));

            poseStack.pushPose();
            // 1.20.1: PoseStack has no mulPose(Matrix4f); multiply the top pose/normal directly.
            poseStack.last().pose().mul(transformation);
            poseStack.last().normal().mul(transformation.normal(transformationNormal));

            for (final GatheredBlock block : entry.blocks()) {
                if (!block.state().hasBlockEntity()) {
                    continue;
                }

                final BlockEntity blockEntity = level.getBlockEntity(block.pos());
                if (blockEntity != null) {
                    // renderSingleBE translates by (pos - "camera"); passing the rotation point as the
                    // camera yields the plot-local base (pos - rotationPoint) the transform expects.
                    beRenderer.renderSingleBE(blockEntity, poseStack, partialTicks, rotationPoint.x(), rotationPoint.y(), rotationPoint.z());
                }
            }

            poseStack.popPose();
        }

        dispatcher.sable$setCameraPosition(null);
    }
}

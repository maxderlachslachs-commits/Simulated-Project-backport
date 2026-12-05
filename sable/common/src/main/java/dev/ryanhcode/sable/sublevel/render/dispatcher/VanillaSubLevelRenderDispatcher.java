package dev.ryanhcode.sable.sublevel.render.dispatcher;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.index.SableTags;
import dev.ryanhcode.sable.mixinterface.BlockEntityRenderDispatcherExtension;
import dev.ryanhcode.sable.mixinterface.dynamic_directional_shading.ModelBlockRendererCacheExtension;
import dev.ryanhcode.sable.render.dynamic_shade.SableChunkShaders;
import dev.ryanhcode.sable.render.dynamic_shade.SableDynamicDirectionalShading;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaChunkedSubLevelRenderData;
import dev.ryanhcode.sable.sublevel.render.vanilla.VanillaSingleSubLevelRenderData;
import foundry.veil.api.client.render.CullFrustum;
import foundry.veil.api.client.render.profiler.RenderProfilerCounter;
import foundry.veil.api.client.render.profiler.VeilRenderProfiler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Vanilla sub-level render dispatcher — <b>single-block path only (Phase-2 S1)</b>.
 *
 * <p>The chunked branch ({@code VanillaChunkedSubLevelRenderData} / {@code SectionRenderDispatcher} /
 * {@code RenderChunk}) is deferred to S2; multi-block sub-levels are skipped here. Block-entity
 * rendering (both single and chunked) is implemented in {@link #renderBlockEntities}, driven by
 * {@code mixin.sublevel_render.block_entity_render.LevelRendererMixin}.</p>
 *
 * <p>1.21 → 1.20.1 render-API translation in {@link #renderAfterSections}: there is no
 * {@code MeshData}/{@code RenderType#draw(MeshData)} and no {@code ShaderInstance#setDefaultUniforms}.
 * We build via {@code Tesselator.getBuilder().begin(...)}/{@code endOrDiscardIfEmpty()}, inline the
 * default shader uniforms by hand (as proven by the throwaway probe), and submit through
 * {@code BufferUploader.draw(RenderedBuffer)} between {@code RenderType#setupRenderState()} /
 * {@code clearRenderState()}.</p>
 */
public class VanillaSubLevelRenderDispatcher implements SubLevelRenderDispatcher {

    // 1.20.1 runs on Java 17 — SequencedSet (Java 21) is unavailable; a LinkedHashSet preserves the
    // solid -> cutout -> translucent layer order we add them in, which is all the original relied on.
    private final Set<RenderType> singleBlockLayers;

    public VanillaSubLevelRenderDispatcher() {
        this.singleBlockLayers = new LinkedHashSet<>();
    }

    /**
     * Checks if this sub-level is a single block, and therefore can use simpler batched rendering
     */
    public static boolean isSingleBlock(final ClientSubLevel subLevel) {
        final BoundingBox3ic bounds = subLevel.getPlot().getBoundingBox();
        final boolean isSingle = bounds != null && bounds.minX() == bounds.maxX() && bounds.minY() == bounds.maxY() && bounds.minZ() == bounds.maxZ();
        if (!isSingle) {
            return false;
        }

        final BlockState blockState = subLevel.getLevel().getBlockState(new BlockPos(bounds.minX(), bounds.minY(), bounds.minZ()));
        return !blockState.is(SableTags.ALWAYS_CHUNK_RENDERING);
    }

    @Override
    public void onResourceManagerReload(@NotNull final ResourceManager resourceManager) {
    }

    @Override
    public SubLevelRenderData resize(final ClientSubLevel subLevel, final SubLevelRenderData renderData) {
        // If the (existing) data kind and the current single-block-ness disagree, rebuild from scratch.
        if (renderData instanceof VanillaSingleSubLevelRenderData ^ isSingleBlock(subLevel)) {
            renderData.close();

            final SubLevelRenderData data = this.createRenderData(subLevel);
            if (data instanceof VanillaChunkedSubLevelRenderData) {
                data.compileSections(PrioritizeChunkUpdates.NEARBY, new RenderRegionCache(), Minecraft.getInstance().gameRenderer.getMainCamera());
            }
            return data;
        }

        // Same kind: a chunked sub-level whose plot bounds changed needs to re-grid and recompile.
        if (renderData instanceof final VanillaChunkedSubLevelRenderData chunkedRenderData) {
            chunkedRenderData.resize();
            chunkedRenderData.compileSections(PrioritizeChunkUpdates.NEARBY, new RenderRegionCache(), Minecraft.getInstance().gameRenderer.getMainCamera());
        }
        return renderData;
    }

    @Override
    public SubLevelRenderData createRenderData(final ClientSubLevel subLevel) {
        if (isSingleBlock(subLevel)) {
            return new VanillaSingleSubLevelRenderData(subLevel);
        }

        // 1.20.1: LevelRenderer.getChunkRenderDispatcher() is public (no accessor needed).
        final ChunkRenderDispatcher sectionRenderDispatcher = Minecraft.getInstance().levelRenderer.getChunkRenderDispatcher();
        return new VanillaChunkedSubLevelRenderData(subLevel, sectionRenderDispatcher);
    }

    @Override
    public void updateCulling(final Iterable<ClientSubLevel> sublevels, final double cameraX, final double cameraY, final double cameraZ, final CullFrustum cullFrustum, final boolean isSpectator) {
        // TODO (matches upstream: no-op)
    }

    @Override
    public void renderSectionLayer(final Iterable<ClientSubLevel> sublevels, final RenderType renderType, final ShaderInstance shader, final double cameraX, final double cameraY, final double cameraZ, final Matrix4f modelView, final Matrix4f projection, final float partialTicks) {
        final VeilRenderProfiler profiler = VeilRenderProfiler.get();
        profiler.push("sublevel_render", RenderProfilerCounter.STANDARD_GEOMETRY);

        // Chunked sub-levels draw their compiled vertex buffers directly here, per layer. Our S1 hook
        // (LevelRenderer#renderChunkLayer @TAIL) passes a null shader, so we bind the chunk shader for this
        // layer ourselves (the same setupRenderState -> getShader -> apply -> draw -> clear pattern the
        // single-block deferred pass uses). Single-block sub-levels are deferred to renderAfterSections.
        boolean chunkedStatePrepared = false;
        boolean anySingleBlock = false;
        ShaderInstance chunkShader = shader;

        for (final ClientSubLevel sublevel : sublevels) {
            final SubLevelRenderData data = sublevel.getRenderData();

            if (!(data instanceof final VanillaChunkedSubLevelRenderData chunkedRenderData)) {
                if (data instanceof VanillaSingleSubLevelRenderData) {
                    anySingleBlock = true;
                }
                continue;
            }

            if (!chunkedStatePrepared) {
                renderType.setupRenderState();
                // Dynamic directional shading: bind our custom sable_chunk_* core shader for this layer if it
                // has loaded. It re-derives per-face brightness from the transformed normal each frame (the mesh
                // was baked flat by the dynamic_directional_shading mixins), so shading tracks the sub-level's
                // rotation. Falls back to the vanilla chunk shader when the custom shader is unavailable.
                final ShaderInstance sableShader = SableDynamicDirectionalShading.isEnabled() ? SableChunkShaders.forLayer(renderType) : null;
                if (sableShader != null) {
                    chunkShader = sableShader;
                } else if (chunkShader == null) {
                    chunkShader = Objects.requireNonNull(RenderSystem.getShader(), "chunk shader");
                }
                // Inlined "setDefaultUniforms" (no ShaderInstance#setDefaultUniforms on 1.20.1). The
                // sub-level transform is multiplied INTO MODEL_VIEW_MATRIX inside renderChunkedSubLevel, so we
                // pass modelView here and let that one place apply modelView * subLevelTransform exactly once.
                applyDefaultUniforms(chunkShader, modelView, projection);
                // NormalMat = inverse of the camera-view rotation (base modelView), constant for all sub-levels
                // this frame; the shader uses it to cancel the camera view and recover the world-space normal.
                applyShadingUniforms(chunkShader, modelView, sableShader != null);
                // Ensure Sampler0 = the block atlas at draw time. ShaderInstance.apply() SKIPS binding a sampler
                // whose RenderSystem.getShaderTexture(slot) is 0; we render at renderChunkLayer @TAIL (after
                // vanilla's clearRenderState may have cleared slot 0), so re-assert the atlas or the shader
                // draws untextured (Sampler2/lightmap is set globally per-frame, so lighting still shows).
                //
                // This MUST NOT be conditional on the custom shader. It was gated on `sableShader != null`
                // until 2026-08-18, i.e. it only ran while dynamic directional shading was enabled - and that
                // feature has been disabled since 2026-07-18. The vanilla chunk shader skips an unbound
                // Sampler0 in exactly the same way, so whether sub-levels came out textured depended on
                // whatever the immediately preceding vanilla pass happened to leave in slot 0. That varies
                // with which chunk layers are in view, which is why the symptom read as "textures vanish at
                // certain camera angles" and as sub-levels borrowing each other's textures.
                RenderSystem.setShaderTexture(0, net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
                // ShaderInstance#apply binds ONLY what sits in the shader's own samplerMap (bytecode: apply()
                // iterates samplerNames and skips a name whose samplerMap.get() is null - it never reads
                // RenderSystem.getShaderTexture). setShaderTexture above feeds a slot array apply() never looks
                // at; the bridge between the two is a 12-slot copy loop vanilla runs inside renderChunkLayer
                // (bc 333-359) right before its own apply(). Our @TAIL draw relied on vanilla having just run
                // that loop on the same shader object - which held until Embeddium, whose overwritten
                // renderChunkLayer body never runs it, leaving samplerMap stale: sub-levels then drew with
                // whatever texture the previous pass left bound, varying with camera angle. Run the same copy
                // vanilla does.
                for (int slot = 0; slot < 12; ++slot) {
                    chunkShader.setSampler("Sampler" + slot, RenderSystem.getShaderTexture(slot));
                }
                chunkShader.apply();
                chunkedStatePrepared = true;
            }

            chunkedRenderData.renderChunkedSubLevel(renderType, chunkShader, modelView, cameraX, cameraY, cameraZ);
        }

        if (chunkedStatePrepared) {
            chunkShader.clear();
            renderType.clearRenderState();
        }

        // Draw single-block sub-level geometry for THIS layer NOW, in the layer's own pass — NOT deferred to the
        // translucent tail. Deferring opaque single-block quads past vanilla's translucent (water) pass let water
        // write depth first, so a block sunk in water was depth-occluded and vanished when viewed from ABOVE the
        // surface (still visible from below). Per-layer drawing (solid in the solid pass, cutout in cutout, etc.)
        // matches the chunked path and lets water composite over the block like ordinary underwater terrain.
        if (anySingleBlock) {
            this.drawSingleBlockLayer(sublevels, renderType, cameraX, cameraY, cameraZ, modelView, projection);
        }

        profiler.pop();
    }

    @Override
    public void renderAfterSections(final Iterable<ClientSubLevel> sublevels, final double cameraX, final double cameraY, final double cameraZ, final Matrix4f modelView, final Matrix4f projection, final float partialTicks) {
        // Single-block sub-levels are now drawn per-layer inside renderSectionLayer (see drawSingleBlockLayer),
        // so this deferred flush is vestigial — kept as a no-op to satisfy the SubLevelRenderDispatcher interface
        // and the S1 renderChunkLayer(translucent)@TAIL hook that still calls it.
    }

    /**
     * Draws the single-block sub-level geometry for ONE render layer, in that layer's own pass. 1.20.1: builds via
     * {@code Tesselator.begin/endOrDiscardIfEmpty} and submits with {@code BufferUploader.draw} between
     * {@code RenderType#setupRenderState()}/{@code clearRenderState()}, inlining the chunk-shader default uniforms
     * ({@link #applyDefaultUniforms}). Called from {@link #renderSectionLayer} so opaque single blocks draw during
     * the solid/cutout passes, before vanilla translucent water writes depth.
     */
    private void drawSingleBlockLayer(final Iterable<ClientSubLevel> sublevels, final RenderType layer, final double cameraX, final double cameraY, final double cameraZ, final Matrix4f modelView, final Matrix4f projection) {
        // Dynamic directional shading for single blocks: the single-block path re-tesselates every frame on the
        // render thread via ModelBlockRenderer.tesselateWithoutAO (it does NOT go through tesselateBlock, so the
        // ModelBlockRendererMixin flag hook does not fire here). Set the per-thread onSubLevel flag around the
        // tesselation directly so the getShade / consumer-wrap injectors neutralize baked shading; the custom
        // core shader bound below then re-applies it from the transformed normal.
        final boolean shade = SableDynamicDirectionalShading.isEnabled();
        final BufferBuilder consumer = Tesselator.getInstance().getBuilder();
        consumer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);

        if (shade) {
            ((ModelBlockRendererCacheExtension) ModelBlockRenderer.CACHE.get()).sable$setOnSubLevel(true);
        }
        try {
            for (final ClientSubLevel sublevel : sublevels) {
                final SubLevelRenderData data = sublevel.getRenderData();
                if (!(data instanceof final VanillaSingleSubLevelRenderData singleRenderData)) {
                    continue;
                }
                singleRenderData.renderSingleBlock(layer, consumer, modelView, cameraX, cameraY, cameraZ);
            }
        } finally {
            if (shade) {
                ((ModelBlockRendererCacheExtension) ModelBlockRenderer.CACHE.get()).sable$setOnSubLevel(false);
            }
        }

        // 1.20.1: nullable end (no MeshData / RenderType#draw).
        final BufferBuilder.RenderedBuffer renderedBuffer = consumer.endOrDiscardIfEmpty();
        if (renderedBuffer != null) {
            layer.setupRenderState();
            // Bind the custom sable_chunk_* shader for this layer if available (single-block geometry is drawn
            // via BufferUploader.draw, which uses RenderSystem.getShader(), so we set it explicitly). The
            // baked normals here are already world-oriented (tesselated with the sub-level pose), and
            // MODEL_VIEW_MATRIX stays at the camera view, so the same NormalMat = inverse(camera view) recovers
            // the world normal as in the chunked path.
            final ShaderInstance sableShader = shade ? SableChunkShaders.forLayer(layer) : null;
            final ShaderInstance shader = sableShader != null ? sableShader : Objects.requireNonNull(RenderSystem.getShader());
            RenderSystem.setShader(() -> shader);
            applyDefaultUniforms(shader, modelView, projection);
            applyShadingUniforms(shader, modelView, sableShader != null);
            final Uniform skyLightScale = shader.getUniform("SableSkyLightScale");
            if (skyLightScale != null) {
                skyLightScale.set(1.0f);
            }
            // Re-assert Sampler0 = block atlas (see chunked path). Unconditional for the same reason:
            // BufferUploader.draw goes through ShaderInstance.apply(), which skips an unbound sampler slot.
            RenderSystem.setShaderTexture(0, net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
            // Same samplerMap copy as the chunked path above: BufferUploader.draw submits raw geometry and
            // apply() binds only the shader's own samplerMap, so populate it from the RenderSystem slots that
            // setupRenderState just configured.
            for (int slot = 0; slot < 12; ++slot) {
                shader.setSampler("Sampler" + slot, RenderSystem.getShaderTexture(slot));
            }
            shader.apply();
            BufferUploader.draw(renderedBuffer);
            shader.clear();
            layer.clearRenderState();
        }
    }

    /**
     * Sets the Sable dynamic-shading uniforms on the given shader (no-ops for the vanilla chunk shader, whose
     * {@code getUniform} returns null for these names). {@code NormalMat} is the INVERSE of the camera-view
     * rotation (the upper-left 3x3 of the base modelView), so the vertex shader can cancel the camera view out
     * of {@code ModelViewMat * Normal} and recover the world-space normal for the face-shade ramp.
     */
    private static void applyShadingUniforms(final ShaderInstance shader, final Matrix4f modelView, final boolean enable) {
        final Uniform normalMat = shader.getUniform("NormalMat");
        if (normalMat != null) {
            normalMat.set(new Matrix3f(modelView).invert());
        }
        final Uniform enableUniform = shader.getUniform("SableEnableNormalLighting");
        if (enableUniform != null) {
            enableUniform.set(enable ? 1.0f : 0.0f);
        }
    }

    /**
     * Inlined replacement for {@code ShaderInstance#setDefaultUniforms(Mode, Matrix4f, Matrix4f, Window)},
     * which does not exist in 1.20.1. Sets exactly the uniforms a chunk-layer (block) shader declares,
     * each null-guarded, pulling fog/colour state from {@link RenderSystem}. Mirrors the proven probe.
     */
    private static void applyDefaultUniforms(final ShaderInstance shader, final Matrix4f modelView, final Matrix4f projection) {
        if (shader.MODEL_VIEW_MATRIX != null) {
            shader.MODEL_VIEW_MATRIX.set(new Matrix4f(modelView));
        }
        if (shader.PROJECTION_MATRIX != null) {
            shader.PROJECTION_MATRIX.set(new Matrix4f(projection));
        }
        if (shader.COLOR_MODULATOR != null) {
            final float[] c = RenderSystem.getShaderColor();
            shader.COLOR_MODULATOR.set(c[0], c[1], c[2], c[3]);
        }
        if (shader.GLINT_ALPHA != null) {
            shader.GLINT_ALPHA.set(RenderSystem.getShaderGlintAlpha());
        }
        if (shader.FOG_START != null) {
            shader.FOG_START.set(RenderSystem.getShaderFogStart());
        }
        if (shader.FOG_END != null) {
            shader.FOG_END.set(RenderSystem.getShaderFogEnd());
        }
        if (shader.FOG_COLOR != null) {
            final float[] f = RenderSystem.getShaderFogColor();
            shader.FOG_COLOR.set(f[0], f[1], f[2], f[3]);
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
        // LIGHT0/LIGHT1 directions and line width are set up by setupRenderState()/RenderSystem already.
    }

    @Override
    public void renderBlockEntities(final Iterable<ClientSubLevel> sublevels, final BlockEntityRenderer blockEntityRenderer, final PoseStack poseStack, final double cameraX, final double cameraY, final double cameraZ, final float partialTick, final net.minecraft.client.renderer.culling.Frustum frustum) {
        final Vector3f cameraPosition = new Vector3f();
        // Scratch for the frustum cull below; reused across every sub-level and block entity this frame.
        final dev.ryanhcode.sable.companion.math.BoundingBox3d cullBox = new dev.ryanhcode.sable.companion.math.BoundingBox3d();
        final Vector3d chunkOffset = new Vector3d();
        final Matrix4f transformation = new Matrix4f();
        final Matrix4f transformationInverse = new Matrix4f();
        final Matrix3f transformationNormal = new Matrix3f();
        final net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher beDispatcher = blockEntityRenderer.getBlockEntityRenderDispatcher();
        final BlockEntityRenderDispatcherExtension dispatcher = (BlockEntityRenderDispatcherExtension) beDispatcher;
        // Scratch list so live chunk BE maps are copied before iteration (renderers may lazily promote
        // pending BEs INTO the map mid-render via LevelChunk.getBlockEntity(IMMEDIATE), e.g. the spring
        // renderer resolving its partner -> ConcurrentModificationException on direct iteration).
        final java.util.List<BlockEntity> blockEntityScratch = new java.util.ArrayList<>();

        for (final ClientSubLevel sublevel : sublevels) {
            final SubLevelRenderData data = sublevel.getRenderData();

            sublevel.renderPose().rotationPoint().negate(chunkOffset.zero());
            data.getTransformation(cameraX, cameraY, cameraZ, transformation);

            transformation.invert(transformationInverse).transformPosition(cameraPosition.zero());
            final Vec3 subLevelCameraPos = new Vec3(cameraPosition.x - chunkOffset.x(), cameraPosition.y - chunkOffset.y(), cameraPosition.z - chunkOffset.z());
            dispatcher.sable$setCameraPosition(subLevelCameraPos);

            // Compose the sub-level transform ON TOP of the camera-rotated renderLevel pose. Vanilla's BE
            // pipeline bakes the camera view rotation into vertices CPU-side (the buffer flush draws with an
            // identity ModelViewMat), so building a FRESH identity PoseStack here dropped the view rotation and
            // sub-level block entities rendered glued to the screen (bed stuck to the camera, tilted only by
            // the ship roll). 1.20.1 has no PoseStack#mulPose(Matrix4f): multiply the top pose matrix directly
            // and right-multiply the top normal matrix by the transform's normal matrix.
            poseStack.pushPose();
            poseStack.last().pose().mul(transformation);
            poseStack.last().normal().mul(transformation.normal(transformationNormal));

            if (data instanceof VanillaChunkedSubLevelRenderData) {
                // 1.20.1 backport fix (sub-level BEs intermittently vanishing): render block entities from the
                // LIVE plot chunks instead of the upstream renderSection.getCompiledChunk()
                // .getRenderableBlockEntities() snapshot. On 1.20.1 that snapshot goes EMPTY in several windows:
                // every resize()/updateRenderData() resets sections to CompiledChunk.UNCOMPILED (whose BE list is
                // empty); far/moving sections rebuild ASYNC (plot-space camera dist^2 >= 768) where each re-dirty
                // cancels the in-flight RebuildTask (createCompileTask -> cancelTasks, javap-verified) so the
                // empty snapshot can persist across many frames; and a compile racing the (re)assembly chunk/BE
                // packets bakes a list WITHOUT the BEs until some later recompile. Upstream 1.21's rebuild
                // pipeline re-lands compiles immediately (no hasAllNeighbors cancel path), masking the window.
                // The live chunk BE map is authoritative and always current; per-BE validity is still enforced by
                // BlockEntityRenderDispatcher.render (hasLevel / type-valid / shouldRender with the plot-space
                // camera substituted by BlockEntityRenderDispatcherMixin), and probed below.
                for (final PlotChunkHolder chunkHolder : sublevel.getPlot().getLoadedChunks()) {
                    final LevelChunk chunk = chunkHolder.getChunk();
                    if (chunk == null || chunk.getBlockEntities().isEmpty()) {
                        continue;
                    }

                    blockEntityScratch.clear();
                    blockEntityScratch.addAll(chunk.getBlockEntities().values());

                    for (final BlockEntity blockEntity : blockEntityScratch) {
                        final net.minecraft.client.renderer.blockentity.BlockEntityRenderer<BlockEntity> renderer = beDispatcher.getRenderer(blockEntity);
                        if (renderer == null) {
                            // No renderer registered — vanilla never draws these; not a cull worth probing.
                            continue;
                        }

                        // FRUSTUM CULL. Upstream never needs one here: it iterates
                        // renderSection.getCompiled().getRenderableBlockEntities(), i.e. only sections already in
                        // renderChunksInFrustum, so visibility culling comes for free. Walking the live chunk BE map
                        // (see the note below, which is load-bearing) loses that, and every block entity of every
                        // loaded plot chunk was being fully rendered every frame regardless of where the camera looks.
                        // Measured with spark on 2026-08-24: renderBlockEntities was 60.4% of the entire render
                        // thread on a machinery-dense ship. The BE box is plot-space, so transform it by the
                        // sub-level pose first (same recipe upstream uses in its block_entity_visible mixin), and
                        // inflate slightly so a box that is exactly on the edge does not pop.
                        if (frustum != null) {
                            final net.minecraft.world.phys.AABB renderBox =
                                    dev.ryanhcode.sable.platform.SableSubLevelRenderPlatform.INSTANCE.getRenderBoundingBox(blockEntity);

                            // An infinite box means "never cull me". Block entities that draw far outside their
                            // own block say so that way - the rope holders return INFINITE_EXTENT_AABB while on a
                            // sub-level, precisely so Forge's world-space cull cannot drop their strand. Feeding
                            // that through the pose transform below yields NaN, and isVisible(NaN) is false, so
                            // culling here dropped exactly the renderers that asked never to be dropped.
                            if (isFinite(renderBox)) {
                                cullBox.set(renderBox);
                                if (!frustum.isVisible(cullBox.transform(sublevel.renderPose(), cullBox).toMojang().inflate(0.5))) {
                                    continue;
                                }
                            }
                        }

                        // NOTE: this walks the live chunk BE map deliberately, INCLUDING the ones vanilla would
                        // partition off as shouldRenderOffScreen. That is why the backport must NOT port upstream's
                        // neoforge block_entity_visible.LevelRendererMixin: upstream splits sub-level BEs between
                        // this dispatcher (non-global) and renderLevel's globalBlockEntities loop (global), and that
                        // mixin un-culls the second half. Here the second half is already drawn right here, so
                        // un-culling the vanilla loop moves presses / mechanical arms / deployers - exactly the
                        // shouldRenderOffScreen renderers - onto the ordinal-1 path instead, which renders them
                        // misplaced and untextured. Tried 2026-08-24 and reverted after the user reproduced it
                        // in-game; do not "restore the missing upstream mixin" again without also fixing that path.

                        // Per-BE validity, mirroring BlockEntityRenderDispatcher.render (with the plot-space camera).
                        if (!blockEntity.hasLevel()
                                || !blockEntity.getType().isValid(blockEntity.getBlockState())
                                || !renderer.shouldRender(blockEntity, subLevelCameraPos)) {
                            continue;
                        }

                        blockEntityRenderer.renderSingleBE(blockEntity, poseStack, partialTick, -chunkOffset.x, -chunkOffset.y, -chunkOffset.z);
                    }
                }
            } else if (data instanceof final VanillaSingleSubLevelRenderData singleRenderData) {
                final BlockEntity renderBlockEntity = singleRenderData.getRenderBlockEntity();
                if (renderBlockEntity != null) {
                    blockEntityRenderer.renderSingleBE(renderBlockEntity, poseStack, partialTick, -chunkOffset.x, -chunkOffset.y, -chunkOffset.z);
                }
            }

            poseStack.popPose();
        }

        dispatcher.sable$setCameraPosition(null);
    }

    private static boolean isFinite(final net.minecraft.world.phys.AABB box) {
        return Double.isFinite(box.minX) && Double.isFinite(box.minY) && Double.isFinite(box.minZ)
                && Double.isFinite(box.maxX) && Double.isFinite(box.maxY) && Double.isFinite(box.maxZ);
    }

    @Override
    public void addDebugInfo(final Consumer<String> consumer) {
    }

    @Override
    public void free() {
    }
}

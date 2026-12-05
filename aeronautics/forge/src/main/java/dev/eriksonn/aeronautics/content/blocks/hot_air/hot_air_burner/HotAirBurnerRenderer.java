package dev.eriksonn.aeronautics.content.blocks.hot_air.hot_air_burner;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.util.SimColors;
import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.index.AeroPartialModels;
import dev.eriksonn.aeronautics.index.client.AeroCoreShaders;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class HotAirBurnerRenderer extends SmartBlockEntityRenderer<HotAirBurnerBlockEntity> {
    // 1.20.1: the FirePalette sampler is bound by hand — Veil resolved it from the pinwheel
    // program JSON's "textures" block, the vanilla core-shader pipeline has no such mechanism.
    private static final ResourceLocation FIRE_PALETTE_TEXTURE = Aeronautics.path("textures/effects/fire_palette.png");

    public HotAirBurnerRenderer(final BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(final HotAirBurnerBlockEntity be, final float partialTicks, final PoseStack ms, final MultiBufferSource buffer, final int light, final int overlay) {
        final float signalStrength = Math.max(0, be.getSignalStrength() / 15F);
        final SuperByteBuffer indicator = CachedBuffers.partial(AeroPartialModels.HOT_AIR_BURNER_INDICATOR, be.getBlockState());
        final VertexConsumer vb = buffer.getBuffer(RenderType.cutoutMipped());
        indicator.light(light)
                .color(SimColors.redstone(signalStrength))
                .renderInto(ms, vb);

        // 1.20.1: the burner_flame Veil program is ported to a vanilla core shader
        // (assets/aeronautics/shaders/core/burner_flame, registered in AeroCoreShaders). If it
        // failed to compile the flame is skipped and only the indicator renders (old shim behavior).
        final ShaderInstance flameShader = AeroCoreShaders.burnerFlame();
        if (signalStrength > 0.0 && flameShader != null) {
            renderFlamePass(be, partialTicks, ms, flameShader);
        }

        super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
    }

    private static void renderFlamePass(final HotAirBurnerBlockEntity be, final float partialTicks, final PoseStack ms, final ShaderInstance shader) {
        ms.pushPose();
        ms.translate(-0.5, 0.35, 0.5);

        final BlockPos pos = be.getBlockPos();
        final Vec3 center = pos.getCenter();

        final Minecraft minecraft = Minecraft.getInstance();
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();

        // Ponder scenes render with a scene-local pose; the ponder camera entity position is the
        // closest stand-in for the viewer. 1.20.1: null-guarded (upstream dereferenced directly).
        if (be.getLevel() instanceof PonderLevel && minecraft.getCameraEntity() != null) {
            camera = minecraft.getCameraEntity().getPosition(partialTicks);
        }

        // Burners on a sublevel (airship) render in sublevel-local space — bring the camera into
        // that space so the billboard faces the real viewer.
        final SubLevel sublevel = Sable.HELPER.getContaining(be);
        if (sublevel != null) {
            camera = sublevel.logicalPose().transformPositionInverse(camera);
        }

        final float angle = (float) Math.atan2(camera.z() - center.z(), camera.x() - center.x());

        final HotAirBurnerBlock.Variant variant = be.getBlockState().getValue(HotAirBurnerBlock.VARIANT);
        final float palette = variant == HotAirBurnerBlock.Variant.FIRE ? 0.25f : 0.75f;

        // 1.20.1: VeilRenderSystem.setShader(location) -> RenderSystem.setShader(supplier); the
        // custom uniforms go through safeGetUniform (a no-op dummy when the uniform is missing,
        // same contract as Veil's getUniformSafe). drawWithShader fills ModelViewMat/ProjMat and
        // the Fog* uniforms from global state right before apply().
        RenderSystem.setShader(AeroCoreShaders::burnerFlame);
        final float flameRenderTime = (float) Mth.lerp(partialTicks, be.lastRenderTime, be.renderTime) + be.getTimeOffset();
        shader.safeGetUniform("FlameRenderTime").set(flameRenderTime);
        shader.safeGetUniform("Intensity").set(be.getFlameIntensity(partialTicks));
        shader.safeGetUniform("Palette").set(palette);
        // Veil bound this from the program JSON's "textures" entry; bind it explicitly here.
        // TextureManager applies the blur+clamp from fire_palette.png.mcmeta on load.
        shader.setSampler("FirePalette", minecraft.getTextureManager().getTexture(FIRE_PALETTE_TEXTURE));

        // Y-axis billboard: rotate around the local pivot (1, 0, 0) = the block's center column so
        // the quad faces the camera horizontally while staying upright (upstream idiom, kept
        // entirely inside the method's own PoseStack).
        ms.rotateAround(Axis.YP.rotation((float) (-angle + Math.PI * 0.5f)), 1.0f, 0.0f, 0.0f);
        renderFlame(ms);
        ms.popPose();
    }

    private static void renderFlame(final PoseStack poseStack) {
        final float size = 2.0f;

        // 1.20.1: Tesselator.getInstance().begin(...) -> getBuilder()+begin, addVertex/setUv ->
        // vertex/uv/endVertex, buildOrThrow() -> end(). Vertices are baked through the pose stack's
        // top matrix (camera transform included) exactly like every other block-entity draw; the
        // global model-view is left untouched, so ModelViewMat matches what batched BER geometry
        // sees at this render stage.
        final BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);

        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();

        final Matrix4f pose = poseStack.last().pose();
        builder.vertex(pose, 0.0f, 0.0f, 0.0f).uv(0.0f, 1.0f).endVertex();
        builder.vertex(pose, size, 0.0f, 0.0f).uv(1.0f, 1.0f).endVertex();
        builder.vertex(pose, size, size, 0.0f).uv(1.0f, 0.0f).endVertex();
        builder.vertex(pose, 0.0f, size, 0.0f).uv(0.0f, 0.0f).endVertex();

        BufferUploader.drawWithShader(builder.end());

        RenderSystem.disableDepthTest();
        RenderSystem.enableCull();
    }
}

package dev.ryanhcode.sable.render.water_occlusion;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.ryanhcode.sable.render.region.SimpleCulledRenderRegion;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.Collection;
import java.util.Set;

import static org.lwjgl.opengl.GL11C.GL_BACK;
import static org.lwjgl.opengl.GL11C.GL_COLOR_BUFFER_BIT;
import static org.lwjgl.opengl.GL11C.GL_DEPTH_BUFFER_BIT;
import static org.lwjgl.opengl.GL11C.GL_FRONT;
import static org.lwjgl.opengl.GL11C.glCullFace;
import static org.lwjgl.opengl.GL11C.glDisable;
import static org.lwjgl.opengl.GL11C.glEnable;
import static org.lwjgl.opengl.GL32C.GL_DEPTH_CLAMP;

/**
 * Manages water occlusion rendering for sub-levels.
 *
 * <p><strong>1.20.1 backport notes</strong> (logic identical to the 1.21 upstream):</p>
 * <ul>
 *   <li>Veil's {@code AdvancedFbo} is unavailable (the backport Veil shim is net/registry only), so the
 *       close/far depth passes render into vanilla {@link TextureTarget}s — their depth attachments are
 *       textures ({@link RenderTarget#getDepthTextureId()}), which is all the translucent shader hookup
 *       needs. The custom clear-depth ({@code 0.0} when the camera is inside a region) is done with
 *       {@link GlStateManager} clear calls, restoring the default clear depth of {@code 1.0} afterwards.</li>
 *   <li>{@code AdvancedFbo.unbind()} is replaced by re-binding the main render target, which is what is
 *       bound at the {@code renderLevel} injection point on 1.20.1 (before the transparency-chain branch,
 *       so the fabulous {@code translucentTarget} has not been bound yet).</li>
 *   <li>Veil's {@code ShaderProgram.unbind()} is unnecessary: on 1.20.1 each region draw goes through
 *       {@code VertexBuffer#drawWithShader}, which clears (unbinds) the shader program after drawing.</li>
 *   <li>The enable toggle stays {@code false} (same default as upstream). Upstream flips it from the client
 *       config once Veil re-processes {@code rendertype_translucent}; on 1.20.1 flipping it on is deferred
 *       until a {@code minecraft:rendertype_translucent} core-shader override supplying the
 *       {@link SableWaterOcclusionPreProcessor} uniforms/samplers exists (same deferral pattern as
 *       {@code SableDynamicDirectionalShading}). Everything is null-guarded, so enabling it early only
 *       costs the depth passes without visual effect.</li>
 * </ul>
 */
@ApiStatus.Internal
public class WaterOcclusionRenderer {
    private final Set<SimpleCulledRenderRegion> regions = new ObjectOpenHashSet<>();
    private TextureTarget closeBuffer;
    private TextureTarget farBuffer;
    private Level level;

    private static boolean isEnabled = false;

    public static boolean isEnabled() {
        return isEnabled;
    }

    public static void setIsEnabled(final boolean isEnabled) {
        WaterOcclusionRenderer.isEnabled = isEnabled;
    }

    @Nullable
    @ApiStatus.Internal
    public SimpleCulledRenderRegion addRegion(final Collection<BlockPos> blocks) {
        if (blocks.isEmpty()) {
            return null;
        }

        final SimpleCulledRenderRegion region = new WaterOcclusionRenderRegion(blocks);
        this.regions.add(region);
        return region;
    }

    public void removeRegion(final SimpleCulledRenderRegion region) {
        region.free();
        this.regions.remove(region);
    }

    private void updateFramebuffers(final boolean needed) {
        final Minecraft minecraft = Minecraft.getInstance();
        final RenderTarget renderTarget = minecraft.getMainRenderTarget();

        if (!needed && this.closeBuffer != null) {
            this.closeBuffer.destroyBuffers();
            this.farBuffer.destroyBuffers();
            this.closeBuffer = null;
            this.farBuffer = null;
        }

        if (needed && (this.closeBuffer == null || renderTarget.width != this.closeBuffer.width || renderTarget.height != this.farBuffer.height)) {
            if (this.closeBuffer != null) {
                this.closeBuffer.destroyBuffers();
                this.farBuffer.destroyBuffers();
            }

            this.closeBuffer = new TextureTarget(renderTarget.width, renderTarget.height, true, Minecraft.ON_OSX);
            this.farBuffer = new TextureTarget(renderTarget.width, renderTarget.height, true, Minecraft.ON_OSX);
            this.closeBuffer.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            this.farBuffer.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
        }
    }

    public void preRenderTranslucent(final Matrix4f modelView, final Matrix4f projMat) {
        if (!isEnabled()) {
            return;
        }

        final WaterOcclusionContainer<?> container = WaterOcclusionContainer.getContainer(this.level);
        final boolean needed = !this.regions.isEmpty() || container == null;

        this.updateFramebuffers(needed);

        if (!needed) {
            return;
        }

        final Vec3 cameraPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();

        this.closeBuffer.bindWrite(true);

        // if we're inside any of the regions, we need to clear the depth to 0
        final boolean cameraOccluded = container.isOccluded(cameraPos);

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.setShader(GameRenderer::getPositionShader);

        glEnable(GL_DEPTH_CLAMP);
        GlStateManager._clearColor(0.0F, 0.0F, 0.0F, 0.0F);
        GlStateManager._clearDepth(cameraOccluded ? 0.0 : 1.0);
        GlStateManager._clear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        GlStateManager._clearDepth(1.0);
        glCullFace(GL_BACK);

        for (final SimpleCulledRenderRegion region : this.regions) {
            region.render(modelView, projMat);
        }

        this.farBuffer.bindWrite(true);
        GlStateManager._clearColor(0.0F, 0.0F, 0.0F, 0.0F);
        GlStateManager._clear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        glCullFace(GL_FRONT);

        for (final SimpleCulledRenderRegion region : this.regions) {
            region.render(modelView, projMat);
        }

        // reset state
        glCullFace(GL_BACK);
        glDisable(GL_DEPTH_CLAMP);
        Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
    }

    public void setupTranslucentShader(final ShaderInstance shader) {
        if (!isEnabled()) {
            return;
        }

        final Uniform uniform = shader.getUniform(SableWaterOcclusionPreProcessor.ENABLE_UNIFORM);

        if (this.closeBuffer == null) {
            if (uniform != null) {
                uniform.set(0.0F);
            }
            return;
        }

        final Window window = Minecraft.getInstance().getWindow();
        final Uniform screenSize = shader.getUniform("ScreenSize");
        if (screenSize != null) {
            screenSize.set((float) window.getWidth(), (float) window.getHeight());
        }
        if (uniform != null) {
            uniform.set(1.0F);
        }

        shader.setSampler(SableWaterOcclusionPreProcessor.CLOSE_SAMPLER_NAME, this.closeBuffer.getDepthTextureId());
        shader.setSampler(SableWaterOcclusionPreProcessor.FAR_SAMPLER_NAME, this.farBuffer.getDepthTextureId());
    }

    public void update() {
        final Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.level != this.level) {
            this.level = minecraft.level;

            this.regions.forEach(SimpleCulledRenderRegion::free);
            this.regions.clear();
        }
    }

}

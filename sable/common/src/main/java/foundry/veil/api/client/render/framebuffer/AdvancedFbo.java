package foundry.veil.api.client.render.framebuffer;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.system.NativeResource;
import org.slf4j.Logger;

import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal backport shim for Veil's {@code AdvancedFbo}.
 *
 * <p>Unlike most of the shim this is <b>functional</b>: it is a plain OpenGL 3.0 framebuffer
 * wrapper (RGBA8 color texture attachments + optional depth texture) with none of Veil's builders
 * for render buffers, mipmaps, formats or wrappers. Diagram screens and the end-sea shadow path
 * render real content through it, so it must actually work. Only the surface Aeronautics uses is
 * mirrored: {@code withSize(...).addColorTextureBuffer().setDepthTextureBuffer().build(true)},
 * bind/clear/free/unbind and the two texture-attachment getters.</p>
 */
public class AdvancedFbo implements NativeResource {

    private static final Logger LOGGER = LogUtils.getLogger();

    private final int width;
    private final int height;
    private final List<AdvancedFboTextureAttachment> colorAttachments;
    private final AdvancedFboTextureAttachment depthAttachment;
    private int id;

    private AdvancedFbo(final int width, final int height, final int colorBuffers, final boolean depthBuffer) {
        RenderSystem.assertOnRenderThreadOrInit();
        this.width = width;
        this.height = height;
        this.colorAttachments = new ArrayList<>(colorBuffers);

        this.id = GlStateManager.glGenFramebuffers();
        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, this.id);

        for (int i = 0; i < colorBuffers; i++) {
            final int texture = GlStateManager._genTexture();
            GlStateManager._bindTexture(texture);
            GlStateManager._texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_MIN_FILTER, GL30C.GL_LINEAR);
            GlStateManager._texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_MAG_FILTER, GL30C.GL_LINEAR);
            GlStateManager._texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_WRAP_S, GL30C.GL_CLAMP_TO_EDGE);
            GlStateManager._texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_WRAP_T, GL30C.GL_CLAMP_TO_EDGE);
            GlStateManager._texImage2D(GL30C.GL_TEXTURE_2D, 0, GL30C.GL_RGBA8, width, height, 0, GL30C.GL_RGBA, GL30C.GL_UNSIGNED_BYTE, (IntBuffer) null);
            GlStateManager._glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0 + i, GL30C.GL_TEXTURE_2D, texture, 0);
            this.colorAttachments.add(new AdvancedFboTextureAttachment(texture));
        }

        if (depthBuffer) {
            final int texture = GlStateManager._genTexture();
            GlStateManager._bindTexture(texture);
            GlStateManager._texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_MIN_FILTER, GL30C.GL_NEAREST);
            GlStateManager._texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_MAG_FILTER, GL30C.GL_NEAREST);
            GlStateManager._texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_WRAP_S, GL30C.GL_CLAMP_TO_EDGE);
            GlStateManager._texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_WRAP_T, GL30C.GL_CLAMP_TO_EDGE);
            GlStateManager._texParameter(GL30C.GL_TEXTURE_2D, GL30C.GL_TEXTURE_COMPARE_MODE, GL30C.GL_NONE);
            GlStateManager._texImage2D(GL30C.GL_TEXTURE_2D, 0, GL30C.GL_DEPTH_COMPONENT24, width, height, 0, GL30C.GL_DEPTH_COMPONENT, GL30C.GL_UNSIGNED_INT, (IntBuffer) null);
            GlStateManager._glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_DEPTH_ATTACHMENT, GL30C.GL_TEXTURE_2D, texture, 0);
            this.depthAttachment = new AdvancedFboTextureAttachment(texture);
        } else {
            this.depthAttachment = null;
        }

        if (colorBuffers > 1) {
            final int[] drawBuffers = new int[colorBuffers];
            for (int i = 0; i < colorBuffers; i++) {
                drawBuffers[i] = GL30C.GL_COLOR_ATTACHMENT0 + i;
            }
            GL30C.glDrawBuffers(drawBuffers);
        }

        final int status = GL30C.glCheckFramebufferStatus(GL30C.GL_FRAMEBUFFER);
        if (status != GL30C.GL_FRAMEBUFFER_COMPLETE) {
            LOGGER.error("AdvancedFbo {}x{} (color={}, depth={}) is incomplete: status 0x{}", width, height, colorBuffers, depthBuffer, Integer.toHexString(status));
        }

        unbind();
    }


    /**
     * Blits this framebuffer's color attachment into {@code target} (nearest filtering, full size).
     * Fallback path used while the Veil post pipeline is deferred on 1.20.1 — lets consumers show
     * the raw render instead of a blank target. Leaves the main render target bound.
     */
    public void blitTo(final AdvancedFbo target) {
        GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, this.id);
        GlStateManager._glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, target.id);
        GlStateManager._glBlitFrameBuffer(0, 0, this.width, this.height,
                0, 0, target.width, target.height,
                GL30C.GL_COLOR_BUFFER_BIT, GL30C.GL_NEAREST);
        unbind();
    }

    public static Builder withSize(final int width, final int height) {
        return new Builder(width, height);
    }

    /**
     * Binds this framebuffer for drawing.
     *
     * @param setViewport whether to also set the GL viewport to this framebuffer's size
     */
    public void bind(final boolean setViewport) {
        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, this.id);
        if (setViewport) {
            RenderSystem.viewport(0, 0, this.width, this.height);
        }
    }

    /**
     * Binds this framebuffer for reading (pixel picking via {@code glReadPixels}).
     */
    public void bindRead() {
        GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, this.id);
    }

    /**
     * Clears the color (and depth, if present) attachments of this framebuffer. Leaves this
     * framebuffer bound, matching the {@code bind(); clear();} idiom of the call sites.
     */
    public void clear() {
        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, this.id);
        GlStateManager._clearColor(0.0f, 0.0f, 0.0f, 0.0f);
        int mask = GL30C.GL_COLOR_BUFFER_BIT;
        if (this.depthAttachment != null) {
            GlStateManager._clearDepth(1.0);
            mask |= GL30C.GL_DEPTH_BUFFER_BIT;
        }
        GlStateManager._clear(mask, Minecraft.ON_OSX);
    }

    /**
     * Binds the main Minecraft render target again (and restores its viewport).
     */
    public static void unbind() {
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
    }

    public AdvancedFboTextureAttachment getColorTextureAttachment(final int attachment) {
        return this.colorAttachments.get(attachment);
    }

    public AdvancedFboTextureAttachment getDepthTextureAttachment() {
        return this.depthAttachment;
    }

    public int getWidth() {
        return this.width;
    }

    public int getHeight() {
        return this.height;
    }

    @Override
    public void free() {
        RenderSystem.assertOnRenderThreadOrInit();
        if (this.id != -1) {
            GlStateManager._glDeleteFramebuffers(this.id);
            this.id = -1;
        }
        for (final AdvancedFboTextureAttachment attachment : this.colorAttachments) {
            GlStateManager._deleteTexture(attachment.getId());
        }
        this.colorAttachments.clear();
        if (this.depthAttachment != null) {
            GlStateManager._deleteTexture(this.depthAttachment.getId());
        }
    }

    /**
     * Mirrors only the builder calls Aeronautics uses.
     */
    public static class Builder {

        private final int width;
        private final int height;
        private int colorBuffers;
        private boolean depthBuffer;

        private Builder(final int width, final int height) {
            this.width = width;
            this.height = height;
        }

        public Builder addColorTextureBuffer() {
            this.colorBuffers++;
            return this;
        }

        public Builder setDepthTextureBuffer() {
            this.depthBuffer = true;
            return this;
        }

        /**
         * @param create ignored — the shim always creates the GL objects immediately
         */
        public AdvancedFbo build(final boolean create) {
            return new AdvancedFbo(this.width, this.height, this.colorBuffers, this.depthBuffer);
        }
    }
}

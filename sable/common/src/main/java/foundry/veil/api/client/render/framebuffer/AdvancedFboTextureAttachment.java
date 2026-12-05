package foundry.veil.api.client.render.framebuffer;

/**
 * Minimal backport shim for Veil's framebuffer texture attachment: a plain handle around the GL
 * texture id backing one attachment of an {@link AdvancedFbo}.
 */
public class AdvancedFboTextureAttachment {

    private final int id;

    AdvancedFboTextureAttachment(final int id) {
        this.id = id;
    }

    /**
     * @return the OpenGL texture id of this attachment
     */
    public int getId() {
        return this.id;
    }
}

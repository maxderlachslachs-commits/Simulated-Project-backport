package dev.ryanhcode.sable.mixin.sky_light_shadow;

import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1 backport note: ported as the same empty shell as upstream (1.21.1), where every injector
 * in this mixin is commented out ("TODO: neo dies"). The disabled upstream code bound the
 * sky-light shadow map texture during {@code renderSectionLayer} (1.20.1: {@code renderChunkLayer}),
 * forced section rendering while drawing the shadow map
 * (1.21.1 {@code SectionRenderDispatcher.CompiledSection#isEmpty} ~ 1.20.1
 * {@code ChunkRenderDispatcher.CompiledChunk#isEmpty(RenderType)}), and skipped entity/particle
 * rendering during the shadow-map pass. If the feature is ever revived it also depends on
 * {@code SableSkyLightShadows}, which is not present in the backport.
 */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
}

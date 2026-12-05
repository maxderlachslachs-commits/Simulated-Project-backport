package dev.ryanhcode.sable.mixin.dynamic_directional_shading;

import dev.ryanhcode.sable.mixinterface.dynamic_directional_shading.ModelBlockRendererCacheExtension;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Adds a per-thread "this section belongs to a sub-level" flag to the mesh-baking cache. Set around block
 * tesselation by {@link ModelBlockRendererMixin} and read by the {@code getShade} / consumer-wrap injectors to
 * neutralize vanilla directional shading for sub-level geometry.
 *
 * <p>1.20.1: {@code ModelBlockRenderer.Cache} is package-private; targeted via the {@code sable.accesswidener}
 * entry that opens the class. The {@code @Unique boolean} defaults to {@code false} (no initializer), so it is
 * unaffected by the toolchain's dropped-field-initializer hazard.</p>
 */
@Mixin(ModelBlockRenderer.Cache.class)
public class ModelBlockRendererCacheMixin implements ModelBlockRendererCacheExtension {

    @Unique
    private boolean sable$onSubLevel;

    @Override
    public void sable$setOnSubLevel(final boolean onSubLevel) {
        this.sable$onSubLevel = onSubLevel;
    }

    @Override
    public boolean sable$getOnSubLevel() {
        return this.sable$onSubLevel;
    }
}

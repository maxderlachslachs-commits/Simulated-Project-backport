package dev.ryanhcode.sable.mixin.dynamic_directional_shading;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.mixinterface.dynamic_directional_shading.ModelBlockRendererCacheExtension;
import dev.ryanhcode.sable.render.dynamic_shade.SableDynamicDirectionalShading;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Removes the baked flat directional shade from the ambient-occlusion mesh path for sub-level geometry, so the
 * custom {@code sable_chunk_*} shader can apply dynamic directional shading instead. Forces the single
 * {@code getShade(Direction, boolean)} call in {@code AmbientOcclusionFace.calculate} to {@code 1.0} while the
 * per-thread {@code onSubLevel} flag is set (AO corner-darkening, which uses a different method, is preserved).
 *
 * <p>1.20.1: {@code ModelBlockRenderer.AmbientOcclusionFace} and {@code ModelBlockRenderer.CACHE} are opened via
 * {@code sable.accesswidener}.</p>
 */
@Mixin(ModelBlockRenderer.AmbientOcclusionFace.class)
public class AmbientOcclusionFaceMixin {

    @WrapOperation(method = "calculate", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/BlockAndTintGetter;getShade(Lnet/minecraft/core/Direction;Z)F"), require = 1)
    private float sable$aoShade(final BlockAndTintGetter instance, final Direction direction, final boolean cull, final Operation<Float> original) {
        final boolean onSubLevel = SableDynamicDirectionalShading.isEnabled() && ((ModelBlockRendererCacheExtension) ModelBlockRenderer.CACHE.get()).sable$getOnSubLevel();
        return onSubLevel ? 1.0f : original.call(instance, direction, cull);
    }
}

package dev.ryanhcode.sable.mixin.water_occlusion;

import dev.ryanhcode.sable.SableClient;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1 backport: upstream targets 1.21 {@code render(DeltaTracker, boolean)}; on 1.20.1 the
 * javap-verified signature is {@code render(float, long, boolean)} (partial ticks / nanos / render
 * level). All three parameters are declared per the all-or-none rule; the body is unchanged.
 */
@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Inject(method = "render", at = @At("HEAD"), require = 1)
    public void sable$updateWaterOcclusionManager(final float partialTicks, final long nanos, final boolean renderLevel, final CallbackInfo ci) {
        SableClient.WATER_OCCLUSION_RENDERER.update();
    }
}

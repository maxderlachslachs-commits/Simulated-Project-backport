package dev.ryanhcode.sable.mixin.sublevel_render;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ViewArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Redirects {@code ViewArea#setDirty(x, y, z, playerChanged)} for sections that fall inside a sub-level's plot
 * to that sub-level's render data, so block changes in a multi-block sub-level mark the corresponding
 * {@code RenderChunk} dirty (and stop vanilla from dirtying its own empty chunk at the far plot coords).
 */
@Mixin(ViewArea.class)
public class ViewAreaMixin {

    @Inject(method = "setDirty", at = @At("HEAD"), cancellable = true)
    private void sable$setDirty(final int x, final int y, final int z, final boolean playerChanged, final CallbackInfo ci) {
        if (Minecraft.getInstance().level == null) {
            return;
        }

        final SubLevelContainer plotContainer = ((SubLevelContainerHolder) Minecraft.getInstance().level).sable$getPlotContainer();
        if (plotContainer == null) {
            return;
        }

        final LevelPlot plot = plotContainer.getPlot(x, z);

        if (plot != null) {
            (((ClientSubLevel) plot.getSubLevel()).getRenderData()).setDirty(x, y, z, playerChanged);
            ci.cancel();
        }
    }
}

package dev.ryanhcode.sable.mixin.plot.lighting;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Off-world-compile enabler: makes {@link RenderChunkRegion} a {@link SubLevelContainerHolder} so when the
 * chunk dispatcher rebuilds a sub-level's plot chunks, the brightness/light queries routed through
 * {@code BlockAndTintGetterMixin} resolve to the SUB-LEVEL's plot light engine rather than the empty world at
 * the far plot coords. The block/fluid reads themselves already come from the plot chunks (S1.5 stores them
 * into the client chunk cache at the plot location).
 */
@Mixin(RenderChunkRegion.class)
public class RenderChunkRegionMixin implements SubLevelContainerHolder {

    @Shadow
    @Final
    protected Level level;

    @Override
    public SubLevelContainer sable$getPlotContainer() {
        return SubLevelContainer.getContainer(this.level);
    }
}

package dev.ryanhcode.sable.forge.mixin.compatibility.embeddium;

import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Embeddium compatibility for sub-level re-meshing (1.20.1 backport of upstream's
 * {@code mixin/sublevel_render/impl/sodium/SodiumWorldRendererMixin}).
 *
 * <p><b>Why this exists.</b> Sable announces block changes inside a sub-level to that sub-level's
 * {@link SubLevelRenderData} from {@code mixin/sublevel_render/ViewAreaMixin}, which hooks
 * {@code ViewArea#setDirty}. In vanilla the sole caller of that method is
 * {@code LevelRenderer#setSectionDirty} (SRG {@code m_109501_}) — javap-verified: the whole body is one
 * {@code invokevirtual ViewArea.m_110859_(IIIZ)V}. Embeddium's
 * {@code me.jellysquid.mods.sodium.mixin.core.render.world.WorldRendererMixin} {@code @Overwrite}s
 * {@code m_109501_} and reroutes it to {@code SodiumWorldRenderer#scheduleRebuildForChunk}, so
 * {@code ViewArea#setDirty} is never invoked again and the ViewArea hook becomes unreachable — silently,
 * with no missing-injector error, because the injection still succeeds and only the CALL SITE vanished.
 * Result: a block placed or broken on an assembled sub-level was never re-meshed and stayed invisible
 * until a relog rebuilt the whole render data. Lighting changes, redstone-lamp state, fluid flow and
 * Create block-state swaps on a ship were all frozen the same way.</p>
 *
 * <p><b>Why this hook point.</b> Embeddium also overwrites {@code setBlocksDirty} ({@code m_109494_}),
 * {@code setSectionDirtyWithNeighbors} ({@code m_109490_}) and {@code setBlockDirty} ({@code m_109732_}),
 * routing them to {@code scheduleRebuildForBlockArea} / {@code scheduleRebuildForChunks}. Both of those
 * tail-call {@code scheduleRebuildForChunk}, so this one method is a total choke point for every terrain
 * dirty under Embeddium; hooking the wider methods too would only double-report.</p>
 *
 * <p><b>Verified against embeddium-0.3.31+mc1.20.1.jar:</b> descriptor {@code scheduleRebuildForChunk(IIIZ)V},
 * no overloads; {@code x/y/z} are SECTION coordinates ({@code scheduleRebuildForBlockArea} applies
 * {@code >> 4} before delegating), the same units {@code ViewArea#setDirty} used, so they feed
 * {@link SubLevelContainer#inBounds(int, int)} / {@link SubLevelContainer#getPlot(int, int)} directly.
 * The class stores its level in a field named {@code world}, NOT {@code level} as upstream shadows — so
 * this deliberately reads {@code Minecraft.getInstance().level} (exactly what ViewAreaMixin does) rather
 * than shadowing anything, which also keeps the mixin resilient across Embeddium versions.</p>
 *
 * <p>Gated by {@code SableForgeMixinPlugin} on mod id {@code embeddium} purely by living in
 * {@code ...mixin.compatibility.embeddium}. {@code targets} is a string rather than a class literal
 * because the forge module has no Embeddium dependency; {@code remap = false} because the target is
 * mod-owned, and no SRG spelling is needed since {@code scheduleRebuildForChunk} is Sodium's own method
 * rather than a vanilla-inherited one.</p>
 */
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
public class SodiumWorldRendererMixin {

    /**
     * Forwards Embeddium's terrain-dirty notification to the sub-level that owns the section, restoring
     * what {@code ViewAreaMixin} provides when Embeddium is absent. The two never both fire: under
     * Embeddium {@code ViewArea#setDirty} has no callers at all, so there is no double-dirty risk.
     *
     * <p>{@code require = 1} (also this config's default) is deliberate — if a future Embeddium renames
     * or removes this method we want a loud startup failure rather than a silent return to the
     * invisible-block bug. See the project's "require=0 masks dead injectors" rule.</p>
     */
    @Inject(method = "scheduleRebuildForChunk(IIIZ)V", at = @At("TAIL"), require = 1)
    private void sable$scheduleRebuildForChunk(final int sectionX, final int sectionY, final int sectionZ,
                                               final boolean playerChanged, final CallbackInfo ci) {
        final Minecraft minecraft = Minecraft.getInstance();

        // Sodium's RenderSectionManager#scheduleRebuild branches to scheduleRebuildOffThread, so this TAIL
        // is reachable off the render thread. VanillaChunkedSubLevelRenderData#setDirty mutates
        // non-concurrent state and touches RenderChunk flags, so marshal when needed. On the client thread
        // it runs inline, preserving the ordering ViewAreaMixin had relative to LevelRenderer#compileChunks.
        if (minecraft.isSameThread()) {
            sable$markSubLevelSectionDirty(sectionX, sectionY, sectionZ, playerChanged);
        } else {
            minecraft.execute(() -> sable$markSubLevelSectionDirty(sectionX, sectionY, sectionZ, playerChanged));
        }
    }

    /**
     * Resolves the owning sub-level from GLOBAL SECTION coordinates and marks its render section dirty.
     * Everything is re-resolved here rather than captured, so a deferred call cannot write into a
     * sub-level or render data that was closed or replaced in the meantime.
     */
    @Unique
    private static void sable$markSubLevelSectionDirty(final int sectionX, final int sectionY, final int sectionZ,
                                                       final boolean playerChanged) {
        final ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        final ClientSubLevelContainer container = SubLevelContainer.getContainer(level);
        // Cheap integer bounds test first: this runs for EVERY terrain dirty in the normal world too.
        if (container == null || !container.inBounds(sectionX, sectionZ)) {
            return;
        }

        final LevelPlot plot = container.getPlot(sectionX, sectionZ);
        if (plot == null) {
            return;
        }

        // Render data is created lazily — a sub-level freshly allocated by a packet has none yet. Same
        // guard as sublevel_render/LevelRendererMixin.
        final SubLevelRenderData renderData = ((ClientSubLevel) plot.getSubLevel()).getRenderData();
        if (renderData == null) {
            return;
        }

        renderData.setDirty(sectionX, sectionY, sectionZ, playerChanged);
    }
}

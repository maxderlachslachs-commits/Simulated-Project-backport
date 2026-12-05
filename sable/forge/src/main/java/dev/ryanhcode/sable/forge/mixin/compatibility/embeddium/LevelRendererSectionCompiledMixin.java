package dev.ryanhcode.sable.forge.mixin.compatibility.embeddium;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderData;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes entities standing on a sub-level render again under Embeddium.
 *
 * <p><b>The bug.</b> Forge's {@code LevelRenderer#renderLevel} entity loop gates every entity on
 * {@code isSectionCompiled(entity.blockPosition())} — javap of the runtime jar
 * (forge-1.20.1-47.4.10-client), offsets 880-906: {@code blockPosition() -> isOutsideBuildHeight(y) ->
 * ifne -> isSectionCompiled(pos) -> ifeq <skip the whole entity>}. Vanilla answers that from its own
 * chunk storage; Embeddium {@code @Overwrite}s {@code isSectionCompiled} (SRG {@code m_202430_}) to
 * {@code SodiumWorldRenderer#isSectionReady(pos >> 4)}, and Sodium's section table knows nothing about
 * sub-level PLOT coordinates (~2.048e7). It therefore answers "not ready" for every position on a ship,
 * and the loop drops the entity before it ever reaches {@code renderEntity}.</p>
 *
 * <p>Diagnosed from probe output: for a plunger stuck to a ship {@code shouldRender} was called 224 times
 * (it sits earlier in the same condition) while {@code LevelRenderer#renderEntity} was called 0 times; for
 * the identical plunger stuck to a static block the same probes gave 5512 renderEntity calls. Symptom: the
 * plunger head on a contraption is invisible, and when that end owns the cable the rope disappears too.</p>
 *
 * <p><b>The fix</b> is upstream's {@code sublevel_render/impl/sodium/LevelRendererMixin#isSectionCompiled},
 * adapted: answer sub-level positions from the sub-level's own {@link SubLevelRenderData} and leave every
 * other position to Embeddium. Implemented as a cancellable HEAD {@code @Inject} rather than upstream's
 * {@code @Overwrite} so Sodium keeps owning the normal-world answer.</p>
 *
 * <p>{@code priority = 1100}: Mixin refuses to inject into a method another mixin merged via
 * {@code @Overwrite} at equal-or-higher priority, and fails the whole mixin class when it happens.
 * Embeddium's WorldRendererMixin is priority 1000, so outranking it makes this injection legal.</p>
 */
@Mixin(value = LevelRenderer.class, priority = 1100)
public class LevelRendererSectionCompiledMixin {

    @Shadow
    @Nullable
    private ClientLevel level;

    // 1.20.1 names this method isChunkCompiled - "isSectionCompiled" is the 1.21 rename, and the refmap
    // has no entry for it, so the injector found no target and hard-failed at boot. Spelled as the SRG name
    // verified directly in the runtime bytecode (offset 903 of the renderLevel entity loop).
    @Inject(method = "m_202430_", at = @At("HEAD"), cancellable = true, require = 1)
    private void sable$isSubLevelSectionCompiled(final BlockPos pos, final CallbackInfoReturnable<Boolean> cir) {
        if (this.level == null) {
            return;
        }

        final ClientSubLevelContainer container = SubLevelContainer.getContainer(this.level);
        // Cheap integer bounds test first: this runs for every entity, every frame.
        if (container == null || !container.inBounds(pos)) {
            return;
        }

        final SubLevel subLevel = Sable.HELPER.getContaining(this.level, pos);
        if (!(subLevel instanceof final ClientSubLevel clientSubLevel)) {
            cir.setReturnValue(false);
            return;
        }

        final SubLevelRenderData renderData = clientSubLevel.getRenderData();
        if (renderData == null) {
            cir.setReturnValue(false);
            return;
        }

        final SectionPos sectionPos = SectionPos.of(pos);
        cir.setReturnValue(renderData.isSectionCompiled(sectionPos.x(), sectionPos.y(), sectionPos.z()));
    }
}

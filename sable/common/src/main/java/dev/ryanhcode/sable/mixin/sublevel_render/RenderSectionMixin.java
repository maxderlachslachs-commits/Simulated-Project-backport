package dev.ryanhcode.sable.mixin.sublevel_render;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.sublevel_render.vanilla.RenderSectionExtension;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Backport of the 1.21 {@code RenderSectionMixin} onto 1.20.1's
 * {@code ChunkRenderDispatcher.RenderChunk}.
 *
 * <p>Two jobs: (1) fire dirty-listeners when a chunk is marked dirty so the chunked sub-level render data
 * can collect dirty chunks; (2) overwrite {@code getDistToPlayerSqr} so build/priority distance accounts for
 * sub-levels. Also adds {@code sable$setCompiled} (no native setter on 1.20.1).</p>
 */
@Mixin(ChunkRenderDispatcher.RenderChunk.class)
public class RenderSectionMixin implements RenderSectionExtension {

    @Shadow
    private AABB bb;
    @Shadow
    private boolean dirty;
    @Shadow
    @Final
    public AtomicReference<ChunkRenderDispatcher.CompiledChunk> compiled;

    @Unique
    private Set<DirtyListener> sable$listeners;
    // Backport fix: Mixin drops @Unique PRIMITIVE field initializers on this toolchain (same class of bug as
    // physics.ServerLevelMixin's sceneID). A plain `private boolean sable$listening = true;` silently stayed
    // false, so the section never fired its dirty-listeners → incremental sub-level re-meshing was dead
    // (contraption geometry changes were never announced dirty). Boxed Boolean needs no initializer: null == the
    // intended default (listening ON).
    @Unique
    private Boolean sable$listeningBox;

    @Inject(method = "setDirty", at = @At("HEAD"))
    public void setDirty(final boolean playerChanged, final CallbackInfo ci) {
        if ((this.sable$listeningBox == null || this.sable$listeningBox) && !this.dirty && this.sable$listeners != null) {
            // 1.21 used VeilRenderSystem.renderThreadExecutor(); on 1.20.1 the client Minecraft instance is the
            // render-thread executor, which is all that matters here.
            Minecraft.getInstance().execute(() -> {
                for (final DirtyListener listener : this.sable$listeners) {
                    listener.markDirty((ChunkRenderDispatcher.RenderChunk) (Object) this);
                }
            });
        }
    }

    /**
     * @author RyanH
     * @reason Fixes distance check to take sublevels into account
     */
    @Overwrite
    public double getDistToPlayerSqr() {
        final ClientLevel level = Minecraft.getInstance().level;
        final Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        final double x = this.bb.minX + 8.0;
        final double y = this.bb.minY + 8.0;
        final double z = this.bb.minZ + 8.0;
        return Sable.HELPER.distanceSquaredWithSubLevels(level, camera.getPosition(), x, y, z);
    }

    @Override
    public void sable$addDirtyListener(final DirtyListener listener) {
        if (this.sable$listeners == null) {
            this.sable$listeners = new ObjectArraySet<>();
        }
        this.sable$listeners.add(listener);
    }

    @Override
    public void sable$setListening(final boolean listening) {
        this.sable$listeningBox = listening;
    }

    @Override
    public void sable$setCompiled(final ChunkRenderDispatcher.CompiledChunk compiled) {
        this.compiled.set(compiled);
    }
}

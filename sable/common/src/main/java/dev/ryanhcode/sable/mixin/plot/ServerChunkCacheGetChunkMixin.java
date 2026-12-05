package dev.ryanhcode.sable.mixin.plot;

import com.mojang.datafixers.util.Either;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

/**
 * 1.20.1: routes {@link ServerChunkCache#getChunk(int, int, ChunkStatus, boolean)} for plot chunks to the
 * plot system directly.
 *
 * <p>{@link ServerChunkCacheMixin} serves plot chunks from {@code getChunkFutureMainThread}, which vanilla
 * {@code getChunk} goes through. Radium (Lithium's {@code world.chunk_access}) overwrites {@code getChunk}
 * with a path that never calls it: it takes the plot holder from {@code getVisibleChunkIfPresent} and tries
 * to schedule it on the vanilla chunk map, which fails with "Chunk not there when requested" the moment a
 * sub-level loads and its plot blocks are touched. Asking {@code getChunkFutureMainThread} here keeps the
 * answer identical to the vanilla path.</p>
 *
 * <p>Separate from {@link ServerChunkCacheMixin} only for the priority: Mixin lets an injector into a method
 * another mixin merged (Radium's overwrite, priority 1000) only from a higher priority. Off-thread calls are
 * left alone; both vanilla and Radium re-enter {@code getChunk} on the main thread.</p>
 */
@Mixin(value = ServerChunkCache.class, priority = 1100)
public abstract class ServerChunkCacheGetChunkMixin {

    @Shadow
    @Final
    public ServerLevel level;

    @Shadow
    @Final
    Thread mainThread;

    @Shadow
    private CompletableFuture<Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure>> getChunkFutureMainThread(final int x, final int z, final ChunkStatus status, final boolean load) {
        throw new AssertionError();
    }

    @Inject(method = "getChunk(IILnet/minecraft/world/level/chunk/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;", at = @At("HEAD"), cancellable = true)
    private void sable$getPlotChunk(final int x, final int z, final ChunkStatus status, final boolean load, final CallbackInfoReturnable<ChunkAccess> cir) {
        if (Thread.currentThread() != this.mainThread) {
            return;
        }

        final SubLevelContainer container = SubLevelContainer.getContainer(this.level);
        if (container != null && container.inBounds(x, z)) {
            cir.setReturnValue(this.getChunkFutureMainThread(x, z, status, load).join().left().orElse(null));
        }
    }
}

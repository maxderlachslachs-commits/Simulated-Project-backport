package dev.ryanhcode.sable.mixin.respawn_point;

import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinterface.respawn_point.ServerPlayerRespawnExtension;
import dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.UUID;

/**
 * 1.20.1 port of the sub-level respawn consumer.
 *
 * <p>Upstream (MC 1.21.1) implemented this entirely inside {@code ServerPlayerMixin} via an
 * {@code @Overwrite} of {@code ServerPlayer.copyRespawnPosition} and an {@code @Redirect} of the inner
 * {@code ServerPlayer.findRespawnAndUseSpawnBlock} call. Neither hook exists on 1.20.1: the respawn
 * position is resolved by the <b>static</b>
 * {@code Player.findRespawnPositionAndUseSpawnBlock(ServerLevel, BlockPos, float, boolean, boolean) -> Optional<Vec3>}
 * invoked directly from {@code PlayerList.respawn(ServerPlayer, boolean)}, and the respawn data is copied
 * onto the fresh player inside that same method. Both pieces therefore live here, in a mixin that targets
 * {@link PlayerList} rather than {@code ServerPlayer}.</p>
 *
 * <p>{@code sable.mixins.json} registers this under the server-side {@code "mixins"} array as
 * {@code "respawn_point.PlayerListMixin"}. Both injectors carry {@code require = 1} so a 1.20.1 target
 * mismatch fails loudly rather than silently no-opping under the config's {@code defaultRequire: 0}.</p>
 */
@Mixin(PlayerList.class)
public class PlayerListMixin {

    /**
     * When the respawning player set spawn on a moving sub-level, resolve the respawn position from that
     * sub-level's tracking point (its current world position) instead of the stale saved block position.
     * Falls back to vanilla when the player has no sub-level respawn point. Also queues the freeze so the
     * fresh player is re-attached to the moving sub-level; that queue is consumed at the TAIL of
     * {@code respawn(...)} by {@code player_freezing.PlayerListMixin} through
     * {@link ServerPlayerRespawnExtension#sable$takeQueuedFreezeFrom(ServerPlayer)}.
     *
     * <p>The enclosing method's arguments ({@code respawningPlayer}, {@code keepEverything}) are appended to
     * the handler so the redirect can read the per-player sub-level respawn state — the redirected call is a
     * {@code static} {@code Player.findRespawnPositionAndUseSpawnBlock}, so it carries no {@code this}.</p>
     */
    @Redirect(
            method = "respawn(Lnet/minecraft/server/level/ServerPlayer;Z)Lnet/minecraft/server/level/ServerPlayer;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;findRespawnPositionAndUseSpawnBlock(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;FZZ)Ljava/util/Optional;"
            ),
            require = 1
    )
    private Optional<Vec3> sable$resolveSubLevelRespawn(final ServerLevel level, final BlockPos blockPos, final float angle, final boolean forced, final boolean alive, final ServerPlayer respawningPlayer, final boolean keepEverything) {
        final ServerPlayerRespawnExtension extension = (ServerPlayerRespawnExtension) respawningPlayer;
        final UUID respawnPoint = extension.sable$getRespawnPoint();

        if (respawnPoint != null) {
            final SubLevelTrackingPointSavedData data = SubLevelTrackingPointSavedData.getOrLoad(level);
            final SubLevelTrackingPointSavedData.TakenLoginPoint point = data.take(respawnPoint, false);

            if (point == null) {
                extension.sable$setRespawnPoint(null);
                return Optional.empty();
            }

            if (point.subLevelId() != null) {
                extension.sable$setQueuedFreeze(Pair.of(point.subLevelId(), point.localAnchor()));
            }

            return Optional.of(JOMLConversion.toMojang(point.position()));
        }

        return Player.findRespawnPositionAndUseSpawnBlock(level, blockPos, angle, forced, alive);
    }

    /**
     * Carry the sub-level respawn point UUID from the old player onto the freshly created respawn player.
     * Mirrors the piece of upstream {@code ServerPlayer.copyRespawnPosition} that assigns
     * {@code sable$respawnPoint} (that method does not exist on 1.20.1). Without this, the new player loses
     * its sub-level respawn point and the following death sends them to stale world coordinates.
     */
    @Inject(
            method = "respawn(Lnet/minecraft/server/level/ServerPlayer;Z)Lnet/minecraft/server/level/ServerPlayer;",
            at = @At("TAIL"),
            require = 1
    )
    private void sable$copyRespawnPoint(final ServerPlayer oldPlayer, final boolean keepEverything, final CallbackInfoReturnable<ServerPlayer> cir) {
        final ServerPlayer newPlayer = cir.getReturnValue();

        if (newPlayer != null) {
            final UUID respawnPoint = ((ServerPlayerRespawnExtension) oldPlayer).sable$getRespawnPoint();
            ((ServerPlayerRespawnExtension) newPlayer).sable$setRespawnPoint(respawnPoint);
        }
    }
}

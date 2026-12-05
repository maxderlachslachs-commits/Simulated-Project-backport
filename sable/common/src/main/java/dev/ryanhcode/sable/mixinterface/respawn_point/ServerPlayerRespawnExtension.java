package dev.ryanhcode.sable.mixinterface.respawn_point;

import it.unimi.dsi.fastutil.Pair;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.UUID;

public interface ServerPlayerRespawnExtension {
    @Nullable UUID sable$getRespawnPoint();

    // 1.20.1 backport: the sub-level respawn consumer lives in a PlayerList mixin (there is no
    // ServerPlayer.copyRespawnPosition / inner findRespawnAndUseSpawnBlock to hook on 1.20.1), so it must
    // mutate these fields on another ServerPlayer instance from outside — hence the explicit setters below.
    void sable$setRespawnPoint(@Nullable UUID respawnPoint);

    void sable$takeQueuedFreezeFrom(ServerPlayer oldPlayer);

    @Nullable Pair<UUID, Vector3d> sable$getQueuedFreeze();

    void sable$setQueuedFreeze(@Nullable Pair<UUID, Vector3d> queuedFreeze);
}

package dev.ryanhcode.sable.mixin.respawn_point;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.player_freezing.PlayerFreezeExtension;
import dev.ryanhcode.sable.mixinterface.respawn_point.ServerPlayerRespawnExtension;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundFreezePlayerPacket;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData;
import foundry.veil.api.network.VeilPacketManager;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin implements ServerPlayerRespawnExtension {

    @Shadow
    @Final
    public MinecraftServer server;
    @Shadow
    public ServerGamePacketListenerImpl connection;
    @Shadow
    private @Nullable BlockPos respawnPosition;
    @Shadow
    private ResourceKey<Level> respawnDimension;
    @Shadow
    private float respawnAngle;
    @Shadow
    private boolean respawnForced;
    @Unique
    @Nullable
    private UUID sable$respawnPoint = null;
    @Unique
    private Pair<UUID, Vector3d> sable$queuedFreeze = null;

    // NOTE: 1.20.1 has no ServerPlayer.findRespawnAndUseSpawnBlock / ServerPlayer.RespawnPosAngle.
    // The respawn-position leaf method is the static Player.findRespawnPositionAndUseSpawnBlock(...)
    // returning Optional<Vec3>, called directly from PlayerList.respawn — so there is no inner call
    // to @Redirect from a ServerPlayer mixin. See the stubbed sub-level respawn note below.

    @Shadow
    public abstract ServerLevel serverLevel();

    @Shadow
    public abstract void sendSystemMessage(Component component);

    @Override
    public @Nullable UUID sable$getRespawnPoint() {
        return this.sable$respawnPoint;
    }

    @Override
    public void sable$setRespawnPoint(@Nullable final UUID respawnPoint) {
        this.sable$respawnPoint = respawnPoint;
    }

    @Inject(method = "setRespawnPosition", at = @At("HEAD"), cancellable = true)
    private void sable$setRespawnPosition(final ResourceKey<Level> resourceKey, @Nullable final BlockPos blockPos, final float f, final boolean bl, final boolean sendMessage, final CallbackInfo ci) {
        final ServerLevel level = this.serverLevel();
        final SubLevelTrackingPointSavedData data = SubLevelTrackingPointSavedData.getOrLoad(level);

        if (this.sable$respawnPoint != null) {
            data.removeTrackingPoint(this.sable$respawnPoint);
            this.sable$respawnPoint = null;
        }

        if (blockPos != null) {
            final SubLevel trackingSubLevel = Sable.HELPER.getContaining(level, blockPos);

            if (trackingSubLevel instanceof final ServerSubLevel serverSubLevel) {
                this.sable$respawnPoint = data.generateTrackingPoint(Vec3.atCenterOf(blockPos), serverSubLevel);

                if (this.sable$respawnPoint != null) {
                    final boolean theSame = blockPos.equals(this.respawnPosition) && resourceKey.equals(this.respawnDimension);
                    if (sendMessage && !theSame) {
                        this.sendSystemMessage(Component.translatable("block.minecraft.set_spawn"));
                    }

                    this.respawnPosition = blockPos;
                    this.respawnDimension = resourceKey;
                    this.respawnAngle = f;
                    this.respawnForced = bl;
                    ci.cancel();
                }
            }
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void sable$addRespawnPoint(final CompoundTag compoundTag, final CallbackInfo ci) {
        if (this.sable$respawnPoint != null) {
            compoundTag.putUUID("RespawnPoint", this.sable$respawnPoint);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void sable$readRespawnPoint(final CompoundTag compoundTag, final CallbackInfo ci) {
        if (compoundTag.hasUUID("RespawnPoint")) {
            this.sable$respawnPoint = compoundTag.getUUID("RespawnPoint");
        }
    }

    // 1.20.1-respawn: The upstream @Overwrite of ServerPlayer.copyRespawnPosition cannot be applied because
    // that method does not exist in 1.20.1 — PlayerList.respawn copies respawn data inline. The carry-over of
    // the sub-level respawn point UUID (sable$respawnPoint) onto the freshly-created player is instead done
    // in respawn_point.PlayerListMixin#sable$copyRespawnPoint (TAIL of PlayerList.respawn), using the new
    // ServerPlayerRespawnExtension#sable$setRespawnPoint setter.

    @Override
    public void sable$takeQueuedFreezeFrom(final ServerPlayer oldPlayer) {
        final ServerPlayerRespawnExtension extension = (ServerPlayerRespawnExtension) oldPlayer;
        final Pair<UUID, Vector3d> queuedFreeze = extension.sable$getQueuedFreeze();

        if (queuedFreeze != null) {
            ((PlayerFreezeExtension) this).sable$freezeTo(queuedFreeze.first(), queuedFreeze.second());
            VeilPacketManager.player((ServerPlayer) (Object) this).sendPacket(new ClientboundFreezePlayerPacket(queuedFreeze.first(), queuedFreeze.second()));
        }
    }

    @Override
    public @Nullable Pair<UUID, Vector3d> sable$getQueuedFreeze() {
        return this.sable$queuedFreeze;
    }

    @Override
    public void sable$setQueuedFreeze(@Nullable final Pair<UUID, Vector3d> queuedFreeze) {
        this.sable$queuedFreeze = queuedFreeze;
    }

    // 1.20.1-respawn: The upstream @Redirect on the inner ServerPlayer.findRespawnAndUseSpawnBlock call
    // (which produced a ServerPlayer.RespawnPosAngle) has no 1.20.1 equivalent: the respawn position is
    // resolved by the static Player.findRespawnPositionAndUseSpawnBlock(ServerLevel, BlockPos, float,
    // boolean, boolean) -> Optional<Vec3>, invoked directly inside PlayerList.respawn. Because that call
    // lives in PlayerList (not ServerPlayer) and is static, the sub-level respawn lookup (taking the
    // tracking point, queueing the freeze) is implemented in respawn_point.PlayerListMixin#sable$resolveSubLevelRespawn,
    // which @Redirects that invocation and reads the per-player sable$respawnPoint of the respawning player.
}

package dev.ryanhcode.sable.mixin.player_freezing;

import com.mojang.authlib.GameProfile;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.player_freezing.PlayerFreezeExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.UUID;

/**
 * Client-side freeze handler for the local player. When the local player is frozen to a sub-level (after login
 * or respawn — the server sends a {@code ClientboundFreezePlayerPacket}), this re-attaches the client player to
 * the moving sub-level once it has finalized, then unfreezes. Without it the freeze is never consumed
 * client-side, so on login the local player falls off/under the ship (client movement is authoritative, so the
 * fall then propagates world coords back to the server and clears its tracking too).
 *
 * <p>1.20.1: {@code LocalPlayer.tick} still calls {@code Level.hasChunkAt(int, int)} early (javap-confirmed), so
 * the redirect fires before the tick's movement.</p>
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin extends Player implements PlayerFreezeExtension {

    public LocalPlayerMixin(final Level level, final BlockPos blockPos, final float f, final GameProfile gameProfile) {
        super(level, blockPos, f, gameProfile);
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;hasChunkAt(II)Z"), require = 1)
    private boolean sable$freezeTicking(final Level instance, final int x, final int z) {
        this.sable$tickStopFreezing();

        final UUID uuid = this.sable$getFrozenToSubLevel();

        if (uuid != null) {
            final SubLevelContainer container = SubLevelContainer.getContainer(this.level());
            assert container != null;
            final ClientSubLevel subLevel = (ClientSubLevel) container.getSubLevel(uuid);

            if (subLevel == null || !subLevel.isFinalized()) {
                return false;
            }

            this.sable$teleport();
            this.sable$freezeTo(null, null);
        }

        return instance.hasChunkAt(x, z);
    }
}

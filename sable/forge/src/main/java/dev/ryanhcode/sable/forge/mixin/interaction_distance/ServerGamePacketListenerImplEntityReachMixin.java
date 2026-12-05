package dev.ryanhcode.sable.forge.mixin.interaction_distance;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.forge.interaction.SableReachHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Sub-level interaction reach — ENTITY side (Forge 1.20.1).
 *
 * <p>Vanilla 1.20.1 gates {@code handleInteract} with {@code AABB.distanceToSqr(eye) < MAX_INTERACTION_DISTANCE}
 * (36.0), but Forge's patch replaces that gate wholesale with {@code ServerPlayer.canReach(Entity, 3.0)}
 * (verified against the forge-merged 1.20.1-47.1.43 jar: the only distance gate in {@code handleInteract} is
 * {@code canReach:(Lnet/minecraft/world/entity/Entity;D)Z} at bytecode offset 77; the dispatch handler
 * {@code ServerGamePacketListenerImpl$1} contains no further distance checks). An entity riding a contraption is
 * stored at plot coords (~2.048E7), so the raw eye distance is ~4e14 and the server silently drops every
 * interaction packet — this was THE server-side blocker for entity interaction on contraptions.</p>
 *
 * <p>We wrap that call: if the target entity belongs to a sub-level and its VISUAL distance (upstream 1.21
 * {@code interaction_distance.PlayerMixin} semantics — eye transformed into plot space, measured against the
 * entity's pick-inflated AABB, Forge {@code isCloseEnough} parity) is within reach, accept; otherwise defer to
 * Forge's original check unchanged, so ordinary entities and anti-cheat behave byte-for-byte as before. This is
 * the 1.20.1 analogue of upstream's cancellable HEAD inject on {@code Player.canInteractWithEntity} (which does
 * not exist before 1.20.5).</p>
 */
@Mixin(ServerGamePacketListenerImpl.class)
public class ServerGamePacketListenerImplEntityReachMixin {

    // 1.20.1: the ENTITY gate in handleInteract is `canReachRaw(Entity, 3.0)` on the Forge version this
    // ships against (47.4.10, bytecode offset 77) — NOT `canReach`, which Forge only uses for the BLOCK
    // gates (handleUseItemOn / ServerPlayerGameMode). Targeting `canReach` here failed injection at
    // runtime; both names must be verified against the FORGE JAR THE INSTANCE RUNS, not the dev one.
    @WrapOperation(
            method = "handleInteract",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;canReachRaw(Lnet/minecraft/world/entity/Entity;D)Z", remap = false)
    )
    private boolean sable$canReachEntity(final ServerPlayer player, final Entity target, final double padding, final Operation<Boolean> original) {
        if (SableReachHelper.canReachSubLevelEntity(player, target, padding)) {
            return true;
        }

        return original.call(player, target, padding);
    }
}

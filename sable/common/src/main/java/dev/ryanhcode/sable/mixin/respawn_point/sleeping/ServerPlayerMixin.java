package dev.ryanhcode.sable.mixin.respawn_point.sleeping;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin extends Entity {

    public ServerPlayerMixin(final EntityType<?> entityType, final Level level) {
        super(entityType, level);
    }

    /**
     * Sleeping on sub-levels: measure the bed's reach in the sub-level's own frame.
     *
     * <p>1.20.1: upstream is a private {@code @Overwrite}, which crashes on class load as soon as another
     * mod's access transformer widens {@code ServerPlayer#isReachableBedBlock} ({@code m_9222_}) to public
     * - see the same note on {@code LivingEntityMixin#sable$setPosToBed}. This injector only answers for
     * a bed on a sub-level; for any other bed the upstream body computed exactly vanilla's test, so
     * vanilla and other mods now run untouched there.</p>
     */
    @Inject(method = "isReachableBedBlock", at = @At("HEAD"), cancellable = true)
    private void sable$isReachableBedBlock(final BlockPos blockPos, final CallbackInfoReturnable<Boolean> cir) {
        final SubLevel subLevel = Sable.HELPER.getContaining(this.level(), blockPos);
        if (subLevel == null) {
            return;
        }

        final Vec3 bedPos = Vec3.atBottomCenterOf(blockPos);
        final Vec3 pos = subLevel.logicalPose().transformPositionInverse(this.position());
        cir.setReturnValue(Math.abs(pos.x - bedPos.x()) <= 3.0 && Math.abs(pos.y - bedPos.y()) <= 2.0 && Math.abs(pos.z - bedPos.z()) <= 3.0);
    }

}

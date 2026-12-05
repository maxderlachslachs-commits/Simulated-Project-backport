package dev.ryanhcode.sable.mixin.respawn_point.sleeping;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity {

    public LivingEntityMixin(final EntityType<?> entityType, final Level level) {
        super(entityType, level);
    }

    /**
     * Sleeping on sub-levels: a bed stored in plot space puts the sleeper at its projected world position.
     *
     * <p>1.20.1: upstream is an {@code @Overwrite} of this method, declared {@code private} like the
     * vanilla target. That breaks the moment any other mod's access transformer widens
     * {@code LivingEntity#setPosToBed} ({@code m_21080_}) to public: Mixin refuses a private overwrite
     * of a public method ("PRIVATE @Overwrite method m_21080_ cannot reduce visibility of PUBLIC target
     * method") and the game dies on class load. An injector does not care about the target's
     * visibility, and it only takes over for a bed that is actually on a sub-level, so an ordinary bed
     * runs vanilla and every other mod's changes untouched. The result for a sub-level bed is the same
     * as upstream's body; for a world bed {@code projectOutOfSubLevel} was the identity anyway.</p>
     */
    @Inject(method = "setPosToBed", at = @At("HEAD"), cancellable = true)
    private void sable$setPosToBed(final BlockPos blockPos, final CallbackInfo ci) {
        if (Sable.HELPER.getContaining(this.level(), blockPos) == null) {
            return;
        }

        final Vector3d coords = JOMLConversion.upFromBottomCenterOf(blockPos, 0.6875);
        this.setPos(JOMLConversion.toMojang(Sable.HELPER.projectOutOfSubLevel(this.level(), coords)));
        ci.cancel();
    }

    // 1.20.1: upstream (common/.../respawn_point/sleeping/LivingEntityMixin.java) targets
    // lambda$stopSleeping$12; on 1.20.1 the LivingEntity#stopSleeping lambda holding the single
    // setPos(DDD)V call is lambda$stopSleeping$11 (verified in both the official-mapped and the SRG
    // Forge 1.20.1 jars - Forge's SRG does not rename lambda synthetics, so the name is the same in
    // dev and in production).
    @SuppressWarnings("UnresolvedMixinReference")
    @Redirect(method = {"method_18404", "lambda$stopSleeping$11"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setPos(DDD)V"), expect = 1, require = 1)
    private void sable$stopSleeping(final LivingEntity instance, final double x, final double y, final double z) {
        final double halfHeight = this.getBoundingBox().getYsize() / 2.0;

        final Vector3d coords = new Vector3d(x, y + halfHeight, z);
        Sable.HELPER.projectOutOfSubLevel(this.level(), coords).sub(0.0, halfHeight, 0.0);
        instance.setPos(JOMLConversion.toMojang(coords));
    }
}

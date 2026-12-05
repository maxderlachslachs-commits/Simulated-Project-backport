package dev.ryanhcode.sable.forge.mixin.compatibility.create.contraptions;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.KinematicContraption;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1 replacement for upstream's {@code AbstractContraptionEntityMixin#setRemoved} override:
 * {@link Entity#setRemoved} is final on 1.20.1, so the plot/physics-pipeline cleanup hooks in at
 * the vanilla method instead, keyed on the {@link KinematicContraption} interface that
 * AbstractContraptionEntityMixin implements (no Create classes touched for non-contraptions).
 */
@Mixin(Entity.class)
public abstract class ContraptionEntityRemovalMixin {

    @Inject(method = "setRemoved", at = @At("HEAD"))
    private void sable$contraptionRemoved(final Entity.RemovalReason removalReason, final CallbackInfo ci) {
        if (!((Object) this instanceof final KinematicContraption contraption)) {
            return;
        }

        final Entity self = (Entity) (Object) this;
        if (!(self.level() instanceof final ServerLevel serverLevel)) {
            return;
        }

        final SubLevel subLevel = Sable.HELPER.getContaining(self);
        if (subLevel instanceof final ServerSubLevel serverSubLevel) {
            serverSubLevel.getPlot().removeContraption(contraption);
        }

        SubLevelPhysicsSystem.require(serverLevel).getPipeline().remove(contraption);
    }
}

package dev.ryanhcode.sable.forge.mixin.compatibility.create.lectern_controller;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.redstone.link.controller.LecternControllerBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.forge.mixinterface.compatibility.create.LecternControllerBlockEntityExtension;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(value = LecternControllerBlockEntity.class, remap = false)
public abstract class LecternControllerBlockEntityMixin extends SmartBlockEntity implements LecternControllerBlockEntityExtension {

    public LecternControllerBlockEntityMixin(final BlockEntityType<?> type, final BlockPos pos, final BlockState state) {
        super(type, pos, state);
    }

    @Shadow
    private UUID user;
    @Unique
    private boolean sable$noDrop;

    @Shadow
    protected abstract void stopUsing(Player player);

    @Inject(method = "dropController", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", remap = true), cancellable = true)
    public void sable$dropController(final BlockState state, final CallbackInfo ci) {
        if (!this.sable$noDrop) {
            return;
        }

        ci.cancel();
        final Entity entity = ((ServerLevel) this.level).getEntity(this.user);
        if (entity instanceof final Player player) {
            this.stopUsing(player);
        }
    }

    // 1.20.1: create 6.0.8's playerInRange calls Player#distanceToSqr(Vec3) (Entity-owned), not
    // Vec3#distanceToSqr(Vec3) as on 6.0.10 - verified in the runtime jar (invokevirtual Player.m_20238_).
    @Redirect(method = "playerInRange", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D", remap = true))
    private static double sable$fixDistanceCheck(final Player instance, final Vec3 target, @Local(argsOnly = true) final Level level) {
        return Sable.HELPER.distanceSquaredWithSubLevels(level, instance.position(), target);
    }

    @Override
    public void sable$setNoDrop() {
        this.sable$noDrop = true;
    }
}

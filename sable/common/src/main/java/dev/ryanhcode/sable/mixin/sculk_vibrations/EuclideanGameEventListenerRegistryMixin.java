package dev.ryanhcode.sable.mixin.sculk_vibrations;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gameevent.EuclideanGameEventListenerRegistry;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Makes sculk/vibration range checks measure distance across sub-levels (using the global distance rather than
 * the raw far-plot coordinates), so a vibration emitted on a moving contraption reaches sculk listeners at its
 * visible world position.
 *
 * <p>1.20.1: {@code getPostableListenerPosition(ServerLevel, Vec3, GameEventListener)} computes the range with
 * {@code Vec3.distanceToSqr(Vec3)} (1.21 used {@code BlockPos.distSqr(Vec3i)}). Retargeted accordingly; the
 * listener position is already a {@link Vec3} here, and {@code Vec3 implements Position}, so both endpoints are
 * passed straight to {@code distanceSquaredWithSubLevels}. {@code require = 1} guards against a silent no-op
 * under the config's {@code defaultRequire: 0}.</p>
 */
@Mixin(EuclideanGameEventListenerRegistry.class)
public class EuclideanGameEventListenerRegistryMixin {

    @WrapOperation(method = "getPostableListenerPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"), require = 1)
    private static double sable$replaceDistance(final Vec3 from, final Vec3 to, final Operation<Double> original, @Local(argsOnly = true) final ServerLevel level) {
        return Sable.HELPER.distanceSquaredWithSubLevels(level, from, to);
    }

}

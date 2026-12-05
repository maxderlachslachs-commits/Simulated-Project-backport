package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.mixinhelpers.entity.entity_riding_sub_level_vehicle.EntityRidingSubLevelVehicleHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

@Mixin(EntityType.class)
public class EntityTypeMixin {

    // 1.20.1/Forge: the target is a lambda, and lambda naming depends on whether Forge PATCHES the class.
    // EntityType is NOT patched, so it arrives straight from the MCPConfig SRG jar where the lambda was given
    // a real SRG name: private static Entity m_185991_(CompoundTag, Level, Function, Entity). The dev-jar name
    // lambda$loadEntityRecursive$7 exists only in a dev run, and refmaps do not cover synthetic lambdas, so
    // without m_185991_ this injector cannot bind in production. (Contrast LivingEntity, which Forge does patch
    // and recompile - there lambda$stopSleeping$11 survives verbatim into the shipped jar.)
    // Verified with javap against forge-1.20.1-47.4.15-client.jar.
    @Inject(method = {"m_185991_", "method_17843", "lambda$loadEntityRecursive$7"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;startRiding(Lnet/minecraft/world/entity/Entity;Z)Z"))
    private static void sable$startRidingEntity(final CompoundTag compoundTag,
                                                final Level level,
                                                final Function function,
                                                final Entity entity,
                                                final CallbackInfoReturnable<Entity> cir,
                                                @Local(ordinal = 1) final Entity newEntity) {
        final SubLevel vehicleSubLevel = Sable.HELPER.getContaining(entity);

        if (vehicleSubLevel != null && EntitySubLevelUtil.shouldKick(newEntity)) {
            final Vec3 pos = EntityRidingSubLevelVehicleHelper.kickRidingEntity(newEntity, vehicleSubLevel);
            newEntity.setPos(pos);
        }
    }

}

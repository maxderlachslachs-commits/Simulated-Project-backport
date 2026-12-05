package dev.ryanhcode.sable.forge.mixin.compatibility.create.tracks;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.graph.TrackGraphBounds;
import com.simibubi.create.content.trains.graph.TrackGraphVisualizer;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Projects the F3 track-graph debug overlay out of sub-levels so it lines up with the rendered
 * tracks.
 */
// 1.20.1: Vec3#distanceTo -> SRG m_82554_ (owner is vanilla; spelled out because the mixin is remap = false).
@Mixin(value = TrackGraphVisualizer.class, remap = false)
public class TrackGraphVisualizerMixin {

    @WrapOperation(method = "debugViewGraph", at = @At(value = "FIELD", target = "Lcom/simibubi/create/content/trains/graph/TrackGraphBounds;box:Lnet/minecraft/world/phys/AABB;", opcode = Opcodes.GETFIELD))
    private static AABB sable$debugViewGraphBounds(final TrackGraphBounds instance,
                                                   final Operation<AABB> original) {
        if (instance.box == null) return original.call(instance);

        final Level level = Minecraft.getInstance().level;
        if (level == null) return original.call(instance);

        final Vec3 center = instance.box.getCenter();
        final SubLevel containing = Sable.HELPER.getContaining(level, center);

        if (containing == null) return original.call(instance);

        return new BoundingBox3d(instance.box).transform(containing.logicalPose()).toMojang();
    }

    @WrapOperation(method = "debugViewGraph", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;m_82554_(Lnet/minecraft/world/phys/Vec3;)D"))
    private static double sable$debugViewGraphDistance(final Vec3 location,
                                                       final Vec3 camera,
                                                       final Operation<Double> original) {
        final Level level = Minecraft.getInstance().level;
        if (level == null) return original.call(location, camera);
        return Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(level, location, camera));
    }

}

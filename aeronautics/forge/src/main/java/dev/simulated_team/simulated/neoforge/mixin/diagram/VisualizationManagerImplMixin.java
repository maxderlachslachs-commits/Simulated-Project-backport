package dev.simulated_team.simulated.neoforge.mixin.diagram;

import dev.simulated_team.simulated.mixin_interface.diagram.VisualizationManagerExtension;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 1.20.1: only flywheel-forge-api is on the compile classpath, so the impl target class cannot be
// referenced directly — switched from @Mixin(VisualizationManagerImpl.class) to the string-target
// form (same class name in flywheel 1.0.x for 1.20.1). remap=false: flywheel methods are not
// Minecraft-mapped.
@Mixin(targets = "dev.engine_room.flywheel.impl.visualization.VisualizationManagerImpl", remap = false)
public class VisualizationManagerImplMixin implements VisualizationManagerExtension {

    @Unique
    private static boolean sable$drawingDiagram = false;

    @Inject(method = "supportsVisualization", at = @At("HEAD"), cancellable = true, remap = false)
    private static void simulated$supportsVisualization(final LevelAccessor level, final CallbackInfoReturnable<Boolean> cir) {
        if (sable$drawingDiagram) {
            cir.setReturnValue(false);
        }
    }

    @Override
    public void sable$setDrawingDiagram(final boolean drawing) {
        sable$drawingDiagram = drawing;
    }
}

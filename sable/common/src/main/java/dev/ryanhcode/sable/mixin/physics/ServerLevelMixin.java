package dev.ryanhcode.sable.mixin.physics;

import dev.ryanhcode.sable.mixinterface.physics.ServerLevelSceneExtension;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ServerLevel.class)
public class ServerLevelMixin implements ServerLevelSceneExtension {

    /**
     * The physics scene id for this level, or {@code null} while unassigned.
     *
     * <p><b>Backport fix — do NOT turn this back into an {@code int} with an initializer.</b> Upstream declares
     * {@code private int sable$sceneID = -1;} and relies on the {@code -1} sentinel in
     * {@code Rapier3D#getID(ServerLevel)} to hand each level a fresh id. Mixin does not merge instance field
     * initializers into the target class, so on this toolchain the field silently stayed at Java's default
     * {@code 0} — never {@code -1} — so the "assign a new id" branch never ran and EVERY dimension shared
     * physics scene 0. That had two compounding effects: each dimension's {@code Rapier3D.initialize} overwrote
     * the shared scene's gravity (the last dimension to load won, so the overworld's datapack gravity was
     * clobbered), and all three dimension pipelines stepped scene 0 every tick — 6 substeps / 0.15s of
     * simulated time per game tick instead of 2 / 0.05s, i.e. triple gravity (~-33 m/s² measured as ~-29).
     *
     * <p>A boxed {@link Integer} needs no initializer: it defaults to {@code null}, which the getter maps back
     * to the {@code -1} sentinel the shared code expects.</p>
     */
    @Unique
    private Integer sable$sceneIDBox;

    @Override
    public int sable$getSceneID() {
        return this.sable$sceneIDBox == null ? -1 : this.sable$sceneIDBox;
    }

    @Override
    public void sable$setSceneID(final int sable$sceneID) {
        this.sable$sceneIDBox = sable$sceneID;
    }
}

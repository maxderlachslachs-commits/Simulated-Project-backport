package dev.ryanhcode.sable.mixinterface.clip_overwrite;

import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

public interface ClipContextExtension {

    /**
     * 1.20.1: the public {@link ClipContext} constructor accepts an {@code Entity} (from which it derives the
     * {@link net.minecraft.world.phys.shapes.CollisionContext}) and does not retain it. To copy a context with new
     * endpoints while preserving the already-resolved block/fluid/collision settings, this rebuilds the context and
     * carries the original fields across.
     */
    ClipContext sable$withEndpoints(Vec3 from, Vec3 to);

    @Nullable SubLevel sable$getIgnoredSubLevel();

    @Nullable Predicate<SubLevel> sable$getSubLevelIgnoring();

    void sable$setIgnoredSubLevel(@Nullable SubLevel sable$ignoredSubLevel);

    void sable$setSubLevelIgnoring(@Nullable Predicate<SubLevel> sable$subLevelIgnoring);

    void sable$setIgnoreMainLevel(boolean ignoreWorld);

    boolean sable$isIgnoreMainLevel();

    void sable$setDoNotProject(boolean doNotProject);

    boolean sable$doNotProject();
}

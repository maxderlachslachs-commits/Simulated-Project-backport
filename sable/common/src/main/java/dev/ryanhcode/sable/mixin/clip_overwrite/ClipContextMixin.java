package dev.ryanhcode.sable.mixin.clip_overwrite;

import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.function.Predicate;

@Mixin(ClipContext.class)
public class ClipContextMixin implements ClipContextExtension {

    @Shadow @Final private ClipContext.Block block;
    @Shadow @Final private ClipContext.Fluid fluid;
    // Backport-only field: upstream 1.21 copies a ClipContext through the public
    // (Vec3, Vec3, Block, Fluid, CollisionContext) ctor, which does not exist on 1.20.1, so we copy
    // through the (…, Entity) ctor and re-plant the resolved CollisionContext. That write is what
    // produced the boot warning "Write access detected to @Final field f_45686_".
    // What ships: javap on forge-1.20.1-47.4.15-client.jar shows
    //   private final net.minecraft.world.phys.shapes.CollisionContext f_45686_;
    // and our own META-INF/accesstransformer.cfg already carries
    //   public-f net.minecraft.world.level.ClipContext f_45686_
    // so ACC_FINAL is stripped at runtime and the putfield is legal. @Mutable states that intent to
    // Mixin so it stops warning (and strips ACC_FINAL itself if it applies before the AT).
    @Shadow @Final @Mutable private net.minecraft.world.phys.shapes.CollisionContext collisionContext;

    @Override
    public ClipContext sable$withEndpoints(final Vec3 from, final Vec3 to) {
        // 1.20.1 public ctor: (Vec3, Vec3, Block, Fluid, Entity). Pass a null entity (the resolved
        // CollisionContext is restored below via the access-widened, mutable field) so the already
        // computed collision settings of the source context are preserved on the copy.
        final ClipContext copy = new ClipContext(from, to, this.block, this.fluid, (Entity) null);
        ((ClipContextMixin) (Object) copy).collisionContext = this.collisionContext;
        return copy;
    }

    @Unique
    @Nullable
    private SubLevel sable$ignoredSubLevel = null;

    @Unique
    private boolean sable$ignoreMainLevel = false;

    @Unique
    private boolean sable$doNotProject = false;

    @Unique
    @Nullable
    private Predicate<SubLevel> sable$subLevelIgnoring = null;

    @Override
    public @Nullable SubLevel sable$getIgnoredSubLevel() {
        return this.sable$ignoredSubLevel;
    }

    @Override
    public @Nullable Predicate<SubLevel> sable$getSubLevelIgnoring() {
        return this.sable$subLevelIgnoring;
    }

    @Override
    public void sable$setIgnoredSubLevel(@Nullable final SubLevel ignoredSubLevel) {
        this.sable$ignoredSubLevel = ignoredSubLevel;
    }

    @Override
    public void sable$setSubLevelIgnoring(@Nullable final Predicate<SubLevel> subLevelIgnoring) {
        this.sable$subLevelIgnoring = subLevelIgnoring;
    }

    @Override
    public void sable$setIgnoreMainLevel(final boolean ignoreWorld) {
        this.sable$ignoreMainLevel = ignoreWorld;
    }

    @Override
    public boolean sable$isIgnoreMainLevel() {
        return this.sable$ignoreMainLevel;
    }

    @Override
    public void sable$setDoNotProject(final boolean doNotProject) {
        this.sable$doNotProject = doNotProject;
    }

    @Override
    public boolean sable$doNotProject() {
        return this.sable$doNotProject;
    }
}

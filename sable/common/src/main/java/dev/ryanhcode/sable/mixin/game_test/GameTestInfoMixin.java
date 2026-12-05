package dev.ryanhcode.sable.mixin.game_test;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameTestInfo.class)
public abstract class GameTestInfoMixin {

    @Shadow
    public abstract ServerLevel getLevel();

    @Shadow
    public abstract AABB getStructureBounds();

    // 1.20.1 adaptation: upstream (1.21) anchors on the ServerLevel.getEntitiesOfClass INVOKE inside succeed()
    // and captures its AABB @Local, but 1.20.1's succeed() is just "if (error == null) finish();" (no entity
    // cleanup, no AABB local). Anchor on the single finish() INVOKE instead - it fires only on the same
    // success branch - and read the bounds via the public getStructureBounds() getter (which is what produced
    // the 1.21 local). Verified via javap: succeed() contains exactly one finish()V INVOKE.
    @Inject(method = "succeed", at = @At(value = "INVOKE", target = "Lnet/minecraft/gametest/framework/GameTestInfo;finish()V"), require = 1)
    public void removeSublevels(final CallbackInfo ci) {
        final SubLevelContainer container = SubLevelContainer.getContainer(this.getLevel());
        if (container != null) {
            for (final SubLevel subLevel : container.queryIntersecting(new BoundingBox3d(this.getStructureBounds()))) {
                container.removeSubLevel(subLevel, SubLevelRemovalReason.REMOVED);
            }
        }
    }
}

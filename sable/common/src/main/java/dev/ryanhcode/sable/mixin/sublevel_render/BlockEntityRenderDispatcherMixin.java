package dev.ryanhcode.sable.mixin.sublevel_render;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.BlockEntityRenderDispatcherExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Makes the vanilla block-entity dispatcher sub-level aware:
 * <ul>
 *   <li>{@code setupAndRender} — scale the packed light color by the sub-level's sky-light so BEs on a
 *       sub-level are lit like the rest of the sub-level, not the world block they physically overlap.</li>
 *   <li>{@code render} — substitute the sub-level-space camera position into
 *       {@code BlockEntityRenderer#shouldRender} so BEs aren't wrongly culled by distance.</li>
 * </ul>
 * 1.20.1 note: {@code setupAndRender} and {@code render} keep the same shapes as 1.21; the redirected
 * {@code LevelRenderer#getLightColor(BlockAndTintGetter, BlockPos)} and
 * {@code BlockEntityRenderer#shouldRender(BlockEntity, Vec3)} signatures are unchanged.
 */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin implements BlockEntityRenderDispatcherExtension {

    @Unique
    private Vec3 sable$cameraPos;


    @Redirect(method = "setupAndRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I"))
    private static int sable$getLightColor(final BlockAndTintGetter blockAndTintGetter, final BlockPos blockPos) {
        final ClientSubLevel subLevel = Sable.HELPER.getContainingClient(blockPos);

        final int existingColor = LevelRenderer.getLightColor(blockAndTintGetter, blockPos);
        return subLevel != null ? subLevel.scaleLightColor(existingColor) : existingColor;
    }

    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;shouldRender(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/phys/Vec3;)Z"), index = 1)
    public Vec3 sable$moveCameraPosForCheck(final Vec3 pCameraPos) {
        return this.sable$cameraPos != null ? this.sable$cameraPos : pCameraPos;
    }

    @Override
    public void sable$setCameraPosition(@Nullable final Vec3 pos) {
        this.sable$cameraPos = pos;
    }
}

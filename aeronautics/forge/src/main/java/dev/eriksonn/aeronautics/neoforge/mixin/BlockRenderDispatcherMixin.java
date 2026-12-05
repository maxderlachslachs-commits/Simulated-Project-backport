package dev.eriksonn.aeronautics.neoforge.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.eriksonn.aeronautics.index.AeroTags;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
// 1.20.1: net.neoforged.neoforge.client.model.data.ModelData -> net.minecraftforge.client.model.data.ModelData
// (the Forge-patched renderBreakingTexture overload has the same shape).
import net.minecraftforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockRenderDispatcher.class)
public class BlockRenderDispatcherMixin {

    // 1.20.1: the ModelData overload is a Forge-added patch (kept named in prod) - remap=false.
    @Dynamic
    @WrapMethod(method = "renderBreakingTexture(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/BlockAndTintGetter;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraftforge/client/model/data/ModelData;)V", remap = false)
    public void renderBreakingTexture(BlockState state, BlockPos pos, BlockAndTintGetter level, PoseStack poseStack, VertexConsumer consumer, ModelData modelData, Operation<Void> original) {
        if (state.is(AeroTags.BlockTags.LEVITITE)) {
            poseStack.pushPose();
            float s = 0.0001f;
            poseStack.translate(-s, -s, -s);
            s *= 2;
            poseStack.scale(1 + s, 1 + s, 1 + s);
            original.call(state, pos, level, poseStack, consumer, modelData);
            poseStack.popPose();
        } else {
            original.call(state, pos, level, poseStack, consumer, modelData);
        }
    }

}

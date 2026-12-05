package dev.ryanhcode.sable.forge.mixin.compatibility.create.behaviour_compatibility.harvester_block_entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import dev.ryanhcode.sable.forge.mixinhelper.compatibility.create.behavior_compatibility.harvester_block_entity.DummyMovementContext;
import dev.ryanhcode.sable.forge.mixinhelper.compatibility.create.harvester.HarvesterTicker;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 1.20.1 / create 6.0.8: the harvester's drop lambda calls MovementBehaviour#dropItem, not the
// 6.0.10-only collectOrDropItem. Verified via javap: lambda$visitNewPosition$0 ends with
// invokevirtual HarvesterMovementBehaviour.dropItem(MovementContext, ItemStack)V.
@Mixin(value = HarvesterMovementBehaviour.class, remap = false)
public class HarvesterBlockEntityUsageMixin {

    @WrapOperation(method = "lambda$visitNewPosition$0", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/contraptions/actors/harvester/HarvesterMovementBehaviour;dropItem(Lcom/simibubi/create/content/contraptions/behaviour/MovementContext;Lnet/minecraft/world/item/ItemStack;)V"))
    public void sable$replaceDropItem(final HarvesterMovementBehaviour instance, final MovementContext movementContext, final ItemStack itemStack, final Operation<Void> original) {
        if (movementContext instanceof DummyMovementContext) {
            HarvesterTicker.dropItem(movementContext.world, itemStack, movementContext.localPos);
        } else {
            original.call(instance, movementContext, itemStack);
        }
    }
}

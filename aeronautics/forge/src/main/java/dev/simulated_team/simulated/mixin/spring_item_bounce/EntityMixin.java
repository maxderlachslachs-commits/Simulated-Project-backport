package dev.simulated_team.simulated.mixin.spring_item_bounce;

import dev.simulated_team.simulated.data.advancements.SimAdvancements;
import dev.simulated_team.simulated.index.SimDataComponents;
import dev.simulated_team.simulated.index.SimItems;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Shadow public abstract void playSound(SoundEvent soundEvent, float f, float g);

    @Shadow private BlockPos blockPosition;

    @Shadow private Level level;

    @Shadow public abstract BlockPos blockPosition();

    @Shadow public abstract Level level();

    @Shadow public abstract Vec3 getPosition(float partialTicks);

    @Redirect(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;updateEntityAfterFallOn(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;)V"))
    private void updateEntityAfterFallOn(final Block instance, final BlockGetter pLevel, final Entity entity) {

        if (entity instanceof final ItemEntity item) {
            final Float bounce = simulated$bounciness(item.getItem());
            if (bounce != null && bounce > 0) {
                entity.setDeltaMovement(entity.getDeltaMovement().multiply(1, -bounce, 1));
                return;
            }
        }

        instance.updateEntityAfterFallOn(pLevel, entity);
    }

    @Inject(method = "checkFallDamage", at = @At(value = "HEAD"))
    private void awardAdvancementBeforeFallReset(final double d, final boolean bl, final BlockState blockState, final BlockPos blockPos, final CallbackInfo ci) {
        if (bl && ((Entity)(Object)this) instanceof final ItemEntity item) {
            final Float bounce = simulated$bounciness(item.getItem());
            if (bounce != null && bounce > 0 && item.fallDistance >= 128 && item.getOwner() instanceof final Player player) {
                SimAdvancements.MUST_COME_UP.awardTo(player);
            }
        }
    }

    /**
     * 1.3.1 made item bounce data driven through the {@code bounciness} data component.
     *
     * <p>1.20.1: there are no default components, so an item cannot carry a stock value the way
     * upstream gives every spring {@code BOUNCINESS = 1f} through its item properties. The NBT key is
     * still honoured when present (so a datapack or another item can opt in exactly as on 1.21), and
     * the spring keeps its own default of 1 when the key is absent.</p>
     */
    @org.spongepowered.asm.mixin.Unique
    private static Float simulated$bounciness(final ItemStack stack) {
        final Float bounce = SimDataComponents.BOUNCINESS.get(stack);
        if (bounce != null) {
            return bounce;
        }
        return stack.is(SimItems.SPRING.get()) ? 1.0f : null;
    }
}

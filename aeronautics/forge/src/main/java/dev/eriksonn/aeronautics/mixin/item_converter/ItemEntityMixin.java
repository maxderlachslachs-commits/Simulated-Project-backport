package dev.eriksonn.aeronautics.mixin.item_converter;

import dev.eriksonn.aeronautics.content.components.Converter;
import dev.eriksonn.aeronautics.content.components.Levitating;
import dev.eriksonn.aeronautics.index.AeroDataComponents;
import dev.eriksonn.aeronautics.index.AeroTags;
// 1.20.1: DataComponentPatch does not exist; components are NBT-shim accessors (AeroDataComponents.Type).
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {

	@Inject(method = "tick", at = @At("TAIL"))
	private void aeronautics$tick(final CallbackInfo ci) {
		final ItemEntity entity = (ItemEntity) (Object) this;
		if(entity.getItem().isEmpty() || entity.isRemoved()) return;

		final ItemStack item = entity.getItem();
		final Level level = entity.level();
		if(AeroDataComponents.CONVERTER.has(item)) {
			final Converter converter = AeroDataComponents.CONVERTER.get(item);
			Converter.tick(level, entity, item, converter);
		}

		if(level.dimension().equals(Level.OVERWORLD) && item.is(AeroTags.ItemTags.CONVERTS_TO_CLOUD_SKIPPER)) {
			// magic cloud number, i have no idea where its actually defined
			if(entity.getY() >= 192 && entity.getY() <= 196 && !AeroDataComponents.CONVERTER.has(item)) {
				// 1.20.1: apply the former DataComponentPatch as direct NBT-shim writes.
				AeroDataComponents.CONVERTER.set(item, Converter.cloudSkipper());
				AeroDataComponents.LEVITATING.set(item, Levitating.DEFAULT);
				entity.setDeltaMovement(entity.getDeltaMovement().scale(0.5f));
			}
		}
	}
}

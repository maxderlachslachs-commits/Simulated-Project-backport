package dev.simulated_team.simulated.content.item_attributes;

import com.simibubi.create.content.logistics.item.filter.attribute.ItemAttribute;
import com.simibubi.create.content.logistics.item.filter.attribute.ItemAttributeType;
import dev.ryanhcode.sable.mixinterface.block_properties.BlockStateExtension;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyTypes;
import dev.simulated_team.simulated.index.SimItemAttributeTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

// 1.20.1: Create 6.x/1.20.1 ItemAttribute uses save/load(CompoundTag) instead of MapCodec/StreamCodec -> record becomes mutable class
public class BlockFrictionItemAttribute implements ItemAttribute {
	private double friction;

	public BlockFrictionItemAttribute(final double friction) {
		this.friction = friction;
	}

	public double friction() {
		return this.friction;
	}

	@Override
	public boolean appliesTo(final ItemStack stack, final Level world) {
		if(stack.getItem() instanceof final BlockItem item) {
			final BlockStateExtension extension = (BlockStateExtension) item.getBlock().defaultBlockState();
			return extension.sable$getProperty(PhysicsBlockPropertyTypes.FRICTION.get()) == this.friction();
		}
		return false;
	}

	@Override
	public ItemAttributeType getType() {
		return SimItemAttributeTypes.BLOCK_FRICTION.get();
	}

	// 1.20.1: NBT save/load replaces codec()/streamCodec()
	@Override
	public void save(final CompoundTag tag) {
		tag.putDouble("value", this.friction);
	}

	@Override
	public void load(final CompoundTag tag) {
		this.friction = tag.getDouble("value");
	}

	@Override
	public String getTranslationKey() {
		return "block_friction";
	}

	@Override
	public Object[] getTranslationParameters() {
		return new Object[]{ this.friction() };
	}

	public static class Type implements ItemAttributeType {

		@Override
		public @NotNull ItemAttribute createAttribute() {
			return new BlockFrictionItemAttribute(1.0);
		}

		@Override
		public List<ItemAttribute> getAllAttributes(final ItemStack stack, final Level level) {
			if(stack.getItem() instanceof final BlockItem item) {
				final BlockStateExtension extension = (BlockStateExtension) item.getBlock().defaultBlockState();
				final double friction = extension.sable$getProperty(PhysicsBlockPropertyTypes.FRICTION.get());
				return List.of(new BlockFrictionItemAttribute(friction));
			}
			return List.of();
		}
	}
}

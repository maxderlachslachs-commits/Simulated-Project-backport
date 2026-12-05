package dev.eriksonn.aeronautics.index;

import dev.eriksonn.aeronautics.Aeronautics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * 1.20.1: {@code Registries.ARMOR_MATERIAL} and the {@code ArmorMaterial} record are 1.20.5+.
 * On 1.20.1 {@code ArmorMaterial} is an interface consumed directly by {@code ArmorItem}, so the
 * goggles material is a plain constant (values mirror the former record: helmet defense 1,
 * enchantability 15, leather equip sound / repair, no toughness or knockback resistance).
 */
public class AeroArmorMaterials {

	public static final ArmorMaterial AVIATORS_GOGGLES = new ArmorMaterial() {
		@Override
		public int getDurabilityForType(final ArmorItem.Type type) {
			// Leather-equivalent durability (helmet: 11 * 5 = 55).
			return switch (type) {
				case HELMET -> 11 * 5;
				case CHESTPLATE -> 16 * 5;
				case LEGGINGS -> 15 * 5;
				case BOOTS -> 13 * 5;
			};
		}

		@Override
		public int getDefenseForType(final ArmorItem.Type type) {
			return type == ArmorItem.Type.HELMET ? 1 : 0;
		}

		@Override
		public int getEnchantmentValue() {
			return 15;
		}

		@Override
		public SoundEvent getEquipSound() {
			return SoundEvents.ARMOR_EQUIP_LEATHER;
		}

		@Override
		public Ingredient getRepairIngredient() {
			return Ingredient.of(Items.LEATHER);
		}

		@Override
		public String getName() {
			return Aeronautics.path("aviators_goggles").toString();
		}

		@Override
		public float getToughness() {
			return 0.0f;
		}

		@Override
		public float getKnockbackResistance() {
			return 0.0f;
		}
	};

	public static void init() {}
}

package dev.eriksonn.aeronautics.index;

import com.mojang.serialization.Codec;
import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.content.components.Converter;
import dev.eriksonn.aeronautics.content.components.Levitating;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * 1.20.1: {@code DataComponentType} does not exist before 1.20.5. Mirrors the simulated
 * {@code SimDataComponents} NBT-shim pattern: each former data component is a codec-backed NBT
 * accessor stored under {@code aeronautics:<name>} in the stack tag. Call sites change shape from
 * {@code stack.has(X)} / {@code stack.get(X)} / {@code stack.set(X, v)} to
 * {@code X.has(stack)} / {@code X.get(stack)} / {@code X.set(stack, v)}.
 *
 * <p>Default components stamped onto items via {@code Item.Properties#component} do not exist on
 * 1.20.1 either; instead items register a per-item default through {@link Type#registerDefault},
 * consulted by {@link Type#has}/{@link Type#get} when the stack carries no explicit tag.</p>
 */
public class AeroDataComponents {

	public static final Type<Levitating> LEVITATING = new Type<>("levitating", Levitating.CODEC);

	public static final Type<Converter> CONVERTER = new Type<>("converter", Converter.CODEC);

	public static void init() {

	}

	/**
	 * NBT-backed replacement for a 1.20.5+ {@code DataComponentType<T>}.
	 */
	public static final class Type<T> {
		private final String key;
		private final Codec<T> codec;
		// 1.20.1: replacement for Item.Properties#component defaults (see class javadoc).
		private final Map<Item, T> itemDefaults = new IdentityHashMap<>();

		private Type(final String name, final Codec<T> codec) {
			this.key = Aeronautics.path(name).toString();
			this.codec = codec;
		}

		public void registerDefault(final Item item, final T value) {
			this.itemDefaults.put(item, value);
		}

		public boolean has(final ItemStack stack) {
			final CompoundTag tag = stack.getTag();
			if (tag != null && tag.contains(this.key))
				return true;
			return this.itemDefaults.containsKey(stack.getItem());
		}

		@Nullable
		public T get(final ItemStack stack) {
			final CompoundTag tag = stack.getTag();
			if (tag != null && tag.contains(this.key))
				return this.codec.parse(NbtOps.INSTANCE, tag.get(this.key)).result().orElse(null);
			return this.itemDefaults.get(stack.getItem());
		}

		public void set(final ItemStack stack, @Nullable final T value) {
			if (value == null) {
				this.remove(stack);
				return;
			}
			final Tag encoded = this.codec.encodeStart(NbtOps.INSTANCE, value).result().orElse(null);
			if (encoded == null)
				return;
			stack.getOrCreateTag().put(this.key, encoded);
		}

		public void remove(final ItemStack stack) {
			final CompoundTag tag = stack.getTag();
			if (tag != null)
				tag.remove(this.key);
		}
	}
}

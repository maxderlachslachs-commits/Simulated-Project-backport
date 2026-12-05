package dev.simulated_team.simulated.multiloader.inventory;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * An info wrapper that holds an item type, and its associated NBT data. Primarly used for Simulated's multiloader inventory structure. <p>
 * In order to generate a wrapper from a given item easily, <b>{@link ItemInfoWrapper#generateFromStack(ItemStack) generateFromStack()}</b> can be used. <p>
 * In order to generate a new item from a given wrapper easily, <b>{@link ItemInfoWrapper#generateFromInfo(ItemInfoWrapper) generateFromInfo()}</b> can be used.
 *
 * <p>1.20.1: data components ({@code DataComponentPatch}) do not exist before 1.20.5 — the item's extra data
 * is carried as the stack's NBT {@link CompoundTag} instead. Factory methods keep their 1.21 signatures so
 * callers are unaffected.</p>
 *
 * @param type The item type of this wrapper
 * @param tag  The stack NBT of this wrapper (nullable — no extra data)
 */
public record ItemInfoWrapper(Item type, @Nullable CompoundTag tag) {

    /**
     * Generates a new wrapper from the given item
     *
     * @param stack The item stack to gather information from.
     * @return A <b>new</b> {@link ItemInfoWrapper} containing the type and NBT from the given item.
     */
    public static ItemInfoWrapper generateFromStack(final ItemStack stack) {
        // 1.20.1: getComponentsPatch() -> getTag() (defensive copy so later stack mutation does not leak in)
        final CompoundTag tag = stack.getTag();
        return new ItemInfoWrapper(stack.getItem(), tag == null ? null : tag.copy());
    }

    /**
     * Generates a new {@link ItemStack} from the given wrapper.
     *
     * @param info The {@link ItemInfoWrapper} to use information from.
     * @return A <b>new</b> {@link ItemStack} containing data from the given wrapper.
     */
    public static @NotNull ItemStack generateFromInfo(final ItemInfoWrapper info) {
        final ItemStack newStack = info.type().getDefaultInstance();
        // 1.20.1: applyComponents(DataComponentPatch) -> setTag(copy)
        if (info.tag() != null) {
            newStack.setTag(info.tag().copy());
        }
        return newStack;
    }
}

package dev.simulated_team.simulated.index;

import com.mojang.serialization.Codec;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.content.blocks.nav_table.navigation_target.NavigationTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 1.20.1: {@code DataComponentType} does not exist before 1.20.5. Each former data component is
 * modelled as a codec-backed NBT accessor stored under {@code simulated:<name>} in the stack tag.
 * Call sites change shape from {@code stack.has(X)} / {@code stack.get(X)} / {@code stack.set(X, v)}
 * to {@code X.has(stack)} / {@code X.get(stack)} / {@code X.set(stack, v)}.
 */
public class SimDataComponents {

    public static final Type<BlockPos> ROPE_FIRST_CONNECTION = new Type<>("rope_first_connection", BlockPos.CODEC);

    public static final Type<UUID> LODESTONE_COMPASS_SUBLEVEL_TRACKER = new Type<>("lodestone_compass_tracker", UUIDUtil.CODEC);

    // 1.3.1: the placer id is a real UUID now, stored as a string (upstream UUIDUtil.STRING_CODEC).
    public static final Type<UUID> COMPASS_PLACER_UUID = new Type<>("compass_placer", UUIDUtil.STRING_CODEC);

    public static final Type<GlobalPos> LAST_PLAYER_DEATH_LOCATION = new Type<>("last_player_death_location", GlobalPos.CODEC);

    // 1.3.1: spring bounce is data driven. Upstream gives every spring a default component of 1f
    // through item properties; 1.20.1 has no default components, so read it with getOrDefault(stack, 1f).
    public static final Type<Float> BOUNCINESS = new Type<>("bounciness", Codec.FLOAT);

    public static final Type<NavigationTarget> TARGET = new Type<>("target", SimRegistries.NAVIGATION_TARGET.byNameCodec());

    public static void register() {}

    /**
     * NBT-backed replacement for a 1.20.5+ {@code DataComponentType<T>}.
     */
    public static final class Type<T> {
        private final String key;
        private final Codec<T> codec;

        private Type(final String name, final Codec<T> codec) {
            this.key = Simulated.path(name).toString();
            this.codec = codec;
        }

        public boolean has(final ItemStack stack) {
            final CompoundTag tag = stack.getTag();
            return tag != null && tag.contains(this.key);
        }

        public T getOrDefault(final ItemStack stack, final T fallback) {
            final T value = this.get(stack);
            return value == null ? fallback : value;
        }

        @Nullable
        public T get(final ItemStack stack) {
            final CompoundTag tag = stack.getTag();
            if (tag == null || !tag.contains(this.key))
                return null;
            return this.codec.parse(NbtOps.INSTANCE, tag.get(this.key)).result().orElse(null);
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

        // 1.20.1: tag-level setter for call sites that only have the stack's tag (e.g. CompassItem#addLodestoneTags)
        public void set(final CompoundTag tag, @Nullable final T value) {
            if (value == null) {
                tag.remove(this.key);
                return;
            }
            final Tag encoded = this.codec.encodeStart(NbtOps.INSTANCE, value).result().orElse(null);
            if (encoded == null)
                return;
            tag.put(this.key, encoded);
        }

        public void remove(final ItemStack stack) {
            final CompoundTag tag = stack.getTag();
            if (tag != null)
                tag.remove(this.key);
        }
    }
}

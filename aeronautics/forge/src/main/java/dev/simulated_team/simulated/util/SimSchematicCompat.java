package dev.simulated_team.simulated.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 1.20.1: in-place downgrade of Create schematics saved on 1.21 (Sable/Aeronautics ships share them).
 *
 * <p>1.21 writes item stacks as {@code id}/{@code count}/{@code components}, block positions as int
 * arrays and Create filters as data components; 1.20.1 expects {@code Count}/{@code tag}, X/Y/Z
 * compounds and the old filter NBT. The tree is rewritten before {@code StructureTemplate#load} reads
 * it. Components without a 1.20.1 equivalent are dropped and reported, and palette entries for blocks
 * this installation does not have are collected so the player can be told they will place as air.</p>
 */
public final class SimSchematicCompat {

    public static final int DATA_VERSION_1_20_1 = 3465;

    /** Keys left by mods that are not part of this pack; they only bloat the NBT. */
    private static final String[] JUNK_KEY_MARKERS = {"aeroclaims", "brewinandchewin", "Railways_"};

    private static final Map<String, Integer> WHITELIST_MODES = Map.of("whitelist_disj", 0, "whitelist_conj", 1, "blacklist", 2);

    private static final String[] FILTER_COMPONENTS = {
            "create:filter_items",
            "create:filter_items_blacklist",
            "create:filter_items_respect_nbt",
            "create:attribute_filter_matched_attributes",
            "create:attribute_filter_whitelist_mode"
    };

    private SimSchematicCompat() {
    }

    public static boolean needsConversion(@Nullable final CompoundTag root) {
        return root != null && root.contains("DataVersion", Tag.TAG_INT) && root.getInt("DataVersion") > DATA_VERSION_1_20_1;
    }

    public static Result convert(final CompoundTag root) {
        final Result result = new Result();
        walk(root, result);
        auditPalette(root, result);
        return result;
    }

    private static void walk(final Tag tag, final Result result) {
        if (tag instanceof final CompoundTag compound) {
            stripJunk(compound, result);
            retagDataVersion(compound, result);
            convertBlockPositions(compound, result);
            if (isItemStack(compound)) {
                convertStack(compound, result);
            }

            for (final String key : new ArrayList<>(compound.getAllKeys())) {
                final Tag child = compound.get(key);
                if (child != null) {
                    walk(child, result);
                }
            }
        } else if (tag instanceof final ListTag list) {
            for (final Tag element : list) {
                walk(element, result);
            }
        }
    }

    private static void retagDataVersion(final CompoundTag compound, final Result result) {
        if (compound.contains("DataVersion", Tag.TAG_INT) && compound.getInt("DataVersion") != DATA_VERSION_1_20_1) {
            compound.putInt("DataVersion", DATA_VERSION_1_20_1);
            result.dataVersions++;
        }
    }

    private static boolean isItemStack(final CompoundTag compound) {
        return compound.contains("id", Tag.TAG_STRING) && compound.contains("count", Tag.TAG_INT);
    }

    private static void convertStack(final CompoundTag compound, final Result result) {
        final int count = compound.getInt("count");
        compound.remove("count");
        compound.putByte("Count", (byte) Mth.clamp(count, -128, 127));
        result.stacks++;

        if (compound.get("components") instanceof final CompoundTag components) {
            compound.remove("components");
            if (components.get("minecraft:custom_data") instanceof final CompoundTag customData) {
                components.remove("minecraft:custom_data");
                compound.put("tag", customData);
            }

            convertFilterComponents(compound, components, result);
            result.droppedComponents.addAll(components.getAllKeys());
        }
    }

    private static CompoundTag stackTo1201(final CompoundTag item, final Result result) {
        final CompoundTag out = new CompoundTag();
        if (item.contains("id", Tag.TAG_STRING)) {
            out.putString("id", item.getString("id"));
        }

        final int count = item.contains("count", Tag.TAG_INT) ? item.getInt("count") : 1;
        out.putByte("Count", (byte) Mth.clamp(count, -128, 127));

        if (item.get("components") instanceof final CompoundTag components) {
            if (components.get("minecraft:custom_data") instanceof final CompoundTag customData) {
                out.put("tag", customData);
            }

            for (final String key : components.getAllKeys()) {
                if (!"minecraft:custom_data".equals(key)) {
                    result.droppedComponents.add(key);
                }
            }
        }

        return out;
    }

    private static void convertBlockPositions(final CompoundTag compound, final Result result) {
        for (final String key : new ArrayList<>(compound.getAllKeys())) {
            if (compound.get(key) instanceof final IntArrayTag array && array.getAsIntArray().length == 3) {
                final int[] xyz = array.getAsIntArray();
                final CompoundTag pos = new CompoundTag();
                pos.putInt("X", xyz[0]);
                pos.putInt("Y", xyz[1]);
                pos.putInt("Z", xyz[2]);
                compound.put(key, pos);
                result.blockPositions++;
            }
        }
    }

    private static void convertFilterComponents(final CompoundTag stack, final CompoundTag components, final Result result) {
        boolean any = false;
        for (final String key : FILTER_COMPONENTS) {
            if (components.contains(key)) {
                any = true;
                break;
            }
        }
        if (!any) {
            return;
        }

        final CompoundTag body;
        if (stack.get("tag") instanceof final CompoundTag existing) {
            body = existing;
        } else {
            body = new CompoundTag();
            stack.put("tag", body);
        }

        if (components.get("create:filter_items") instanceof final ListTag entries) {
            components.remove("create:filter_items");
            final ListTag items = new ListTag();
            for (final Tag row : entries) {
                if (row instanceof final CompoundTag rowTag && rowTag.get("item") instanceof final CompoundTag item) {
                    final CompoundTag converted = stackTo1201(item, result);
                    converted.putInt("Slot", rowTag.contains("slot", Tag.TAG_INT) ? rowTag.getInt("slot") : 0);
                    items.add(converted);
                }
            }

            final CompoundTag handler = new CompoundTag();
            handler.put("Items", items);
            handler.putInt("Size", 18);
            body.put("Items", handler);
            result.filters++;
            result.filterEntries += items.size();
        }

        if (components.contains("create:filter_items_blacklist")) {
            body.putBoolean("Blacklist", asBoolean(components.get("create:filter_items_blacklist")));
            components.remove("create:filter_items_blacklist");
        }

        if (components.contains("create:filter_items_respect_nbt")) {
            body.putBoolean("RespectNBT", asBoolean(components.get("create:filter_items_respect_nbt")));
            components.remove("create:filter_items_respect_nbt");
        }

        if (components.contains("create:attribute_filter_whitelist_mode", Tag.TAG_STRING)) {
            final String mode = components.getString("create:attribute_filter_whitelist_mode").toLowerCase(Locale.ROOT);
            body.putInt("WhitelistMode", WHITELIST_MODES.getOrDefault(mode, 0));
            components.remove("create:attribute_filter_whitelist_mode");
        }

        if (components.get("create:attribute_filter_matched_attributes") instanceof final ListTag matched) {
            components.remove("create:attribute_filter_matched_attributes");
            final ListTag out = new ListTag();
            for (final Tag row : matched) {
                if (row instanceof final CompoundTag rowTag
                        && rowTag.get("attribute") instanceof final CompoundTag attribute
                        && attribute.contains("type", Tag.TAG_STRING)) {
                    final CompoundTag entry = new CompoundTag();
                    entry.putString("attributeId", attribute.getString("type"));
                    if (attribute.get("value") instanceof final CompoundTag value) {
                        for (final String key : value.getAllKeys()) {
                            final Tag sub = value.get(key);
                            if (sub != null) {
                                entry.put(key, sub);
                            }
                        }
                    }
                    entry.putBoolean("Inverted", asBoolean(rowTag.get("inverted")));
                    out.add(entry);
                }
            }

            body.put("MatchedAttributes", out);
            result.filters++;
            result.filterEntries += out.size();
        }
    }

    private static boolean asBoolean(@Nullable final Tag tag) {
        return tag instanceof final NumericTag number && number.getAsByte() != 0;
    }

    private static void stripJunk(final CompoundTag compound, final Result result) {
        for (final String key : new ArrayList<>(compound.getAllKeys())) {
            for (final String marker : JUNK_KEY_MARKERS) {
                if (key.contains(marker)) {
                    compound.remove(key);
                    result.junkKeys++;
                    break;
                }
            }
        }
    }

    private static void auditPalette(final CompoundTag root, final Result result) {
        if (root.get("sub_levels") instanceof final ListTag subLevels) {
            for (final Tag sub : subLevels) {
                if (sub instanceof final CompoundTag subTag) {
                    auditPalette(subTag, result);
                }
            }
        }

        if (root.get("palette") instanceof final ListTag palette) {
            for (final Tag entry : palette) {
                if (entry instanceof final CompoundTag entryTag && entryTag.contains("Name", Tag.TAG_STRING)) {
                    final String name = entryTag.getString("Name");
                    final ResourceLocation id = ResourceLocation.tryParse(name);
                    if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
                        result.missingBlocks.add(name);
                    }
                }
            }
        }
    }

    public static String describeMissing(final Set<String> missing, final int limit) {
        final List<String> names = new ArrayList<>(missing);
        if (names.size() <= limit) {
            return String.join(", ", names);
        }
        return String.join(", ", names.subList(0, limit)) + " +" + (names.size() - limit);
    }

    public static final class Result {
        public int stacks;
        public int dataVersions;
        public int blockPositions;
        public int filters;
        public int filterEntries;
        public int junkKeys;
        public final Set<String> droppedComponents = new LinkedHashSet<>();
        public final Set<String> missingBlocks = new LinkedHashSet<>();

        public boolean changedAnything() {
            return this.dataVersions + this.stacks + this.blockPositions + this.filters + this.junkKeys > 0;
        }

        @Override
        public String toString() {
            return "DataVersion x" + this.dataVersions
                    + ", stacks " + this.stacks
                    + ", block positions " + this.blockPositions
                    + ", filters " + this.filters + " (" + this.filterEntries + " entries)"
                    + ", junk keys " + this.junkKeys
                    + (this.droppedComponents.isEmpty() ? "" : ", dropped components " + this.droppedComponents);
        }
    }
}

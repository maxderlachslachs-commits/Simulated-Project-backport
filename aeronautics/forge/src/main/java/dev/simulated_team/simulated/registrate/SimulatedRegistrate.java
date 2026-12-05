package dev.simulated_team.simulated.registrate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.builders.Builder;
import com.tterrag.registrate.util.entry.RegistryEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import dev.simulated_team.simulated.client.BlockPropertiesTooltip;
import dev.simulated_team.simulated.content.blocks.nav_table.navigation_target.NavigationTarget;
import dev.simulated_team.simulated.index.SimRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
// 1.20.1: registrate resolves entries through Forge RegistryObject, not neoforge DeferredHolder.
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class SimulatedRegistrate extends CreateRegistrate {

    public static final Set<String> MODS = new HashSet<>();
    public static final List<Supplier<Item>> TAB_ITEMS = Collections.synchronizedList(new ArrayList<>());
    public static final Map<ResourceLocation, ResourceLocation> ITEM_TO_SECTION = new ConcurrentHashMap<>();

    private static final Map<ResourceLocation, Supplier<ItemLike>> NAVIGATION_TARGET_ITEMS = new ConcurrentHashMap<>();

    private ResourceLocation currentSection;

    public SimulatedRegistrate(final ResourceLocation initialSection, final String modId) {
        super(modId);
        this.currentSection = initialSection;
        MODS.add(modId);
    }

    public SimulatedRegistrate inSection(final ResourceLocation section) {
        this.currentSection = section;
        return this;
    }

    public <T> Codec<T> byNameCodecExpanded(final ResourceKey<? extends Registry<T>> key) {
        return ResourceLocation.CODEC.flatXmap((resourceLoc) -> {
            T gatheredEntry = null;
            for (final RegistryEntry<T> entry : this.getAll(key)) {
                if (entry.getId().equals(resourceLoc)) {
                    gatheredEntry = entry.get();
                    break;
                }
            }

            if (gatheredEntry != null) {
                return DataResult.success(gatheredEntry);
            } else {
                return DataResult.error(() -> "Unknown registry element in " + key + ":" + resourceLoc);
            }
        }, (T) -> {
            ResourceLocation id = null;
            for (final RegistryEntry<T> entry : this.getAll(key)) {
                if (entry.is(T)) {
                    id = entry.getId();
                    break;
                }
            }

            if (id != null) {
                return DataResult.success(id);
            } else {
                return DataResult.error(() -> "Unknown registry element in " + key + ":" + T);
            }
        });
    }

    public static ResourceLocation sectionOf(final Item item) {
        return ITEM_TO_SECTION.get(BuiltInRegistries.ITEM.getKey(item));
    }

    @Override
    @SuppressWarnings("unchecked")
    protected <R, T extends R> @NotNull RegistryEntry<T> accept(final String name, final ResourceKey<? extends Registry<R>> type, final Builder<R, T, ?, ?> builder, final NonNullSupplier<? extends T> creator, final NonNullFunction<RegistryObject<T>, ? extends RegistryEntry<T>> entryFactory) {
        final RegistryEntry<T> entry = super.accept(name, type, builder, creator, entryFactory);

        if (type.equals(Registries.ITEM)) {
            final RegistryEntry<? extends Item> itemEntry = (RegistryEntry<? extends Item>) entry;
            TAB_ITEMS.add(itemEntry::get);
            ITEM_TO_SECTION.put(entry.getId(), this.currentSection);
        }

        return entry;
    }

    public void addExtraItem(final ResourceLocation item) {
        TAB_ITEMS.add(() -> BuiltInRegistries.ITEM.get(item));
        ITEM_TO_SECTION.put(item, this.currentSection);
    }

    // 1.20.1: the custom Sim registries (navigation_target / property_tooltip) are the Veil-shim's
    // SYNCHRONOUS MappedRegistry instances, deliberately unknown to Forge's RegistryManager (Sable
    // needs clinit-time registration). Routing these through Registrate#simple created Forge
    // RegistryObjects whose object-holder resolution then failed with "Unable to find registry with
    // key simulated:..." at postRegisterEvents. Register directly + immediately instead; callers
    // only need Supplier semantics.
    @SuppressWarnings("unchecked")
    public <T extends NavigationTarget> Supplier<T> navTarget(final String name, final NonNullSupplier<T> navTableItem, Supplier<ItemLike> itemSupplier) {
        final ResourceLocation id = new ResourceLocation(this.getModid(), name);
        final T value = navTableItem.get();
        Registry.register((Registry<NavigationTarget>) SimRegistries.NAVIGATION_TARGET, id, value);
        NAVIGATION_TARGET_ITEMS.put(id, itemSupplier);
        return () -> value;
    }

    public <T extends NavigationTarget> Supplier<T> navTarget(final String name, final NonNullSupplier<T> navTableItem, ItemLike item) {
        return navTarget(name, navTableItem, () -> item);
    }

    @SuppressWarnings("unchecked")
    public <T extends BlockPropertiesTooltip.Entry> Supplier<T>
            propertyTooltip(final String name, final NonNullSupplier<T> tooltipFunction) {
        final ResourceLocation id = new ResourceLocation(this.getModid(), name);
        final T value = tooltipFunction.get();
        Registry.register((Registry<BlockPropertiesTooltip.Entry>) SimRegistries.PROPERTY_TOOLTIP, id, value);
        return () -> value;
    }

    /**
     * 1.20.1: default data components do not exist before 1.20.5 - instead of stamping a default
     * TARGET component onto nav-target items, consumers resolve the target of an item through
     * this lookup (falling back to it when the stack carries no explicit SimDataComponents.TARGET).
     */
    @Nullable
    public static NavigationTarget navigationTargetOf(final Item item) {
        for (final Map.Entry<ResourceLocation, Supplier<ItemLike>> entry : NAVIGATION_TARGET_ITEMS.entrySet()) {
            if (entry.getValue().get().asItem() == item) {
                return SimRegistries.NAVIGATION_TARGET.get(entry.getKey());
            }
        }
        return null;
    }
}

package dev.simulated_team.simulated.neoforge.service;

import com.simibubi.create.AllTags;
import dev.simulated_team.simulated.service.SimItemService;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ForgeHooks;

public class NeoForgeSimItemService implements SimItemService {

    /**
     * 1.20.1: upstream calls {@code stack.getBurnTime(RecipeType.SMELTING)} and that is correct on
     * NeoForge 1.21, where it resolves the full fuel value. On Forge 1.20.1 the identically-named
     * extension is only the per-ITEM OVERRIDE hook: {@code IForgeItem#getBurnTime} defaults to
     * {@code -1} ("no opinion", bytecode {@code iconst_m1; ireturn}), and the vanilla furnace fuel map
     * is consulted by {@link ForgeHooks#getBurnTime} instead (it maps -1 -> VANILLA_BURNS lookup and
     * then fires FurnaceFuelBurnTimeEvent so other mods can weigh in).
     *
     * <p>Copying the upstream line verbatim therefore compiled cleanly and returned -1 for EVERY
     * ordinary fuel — coal, charcoal, planks, sticks, lava buckets — while items whose Item class
     * overrides the hook (Create's Blaze Cake -> 6400) kept working. That is exactly the reported
     * symptom: the portable engine refused coal but accepted blaze cake. It also silently disabled
     * the by-product/ash branch, which tests {@code getBurnTime(...) == 0} and never saw 0.</p>
     */
    public int getBurnTime(final ItemStack stack) {
        return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
    }

    @Override
    public int getSuperheatedBurnTime(final ItemStack stack) {
        // 1.20.1: NeoForge data map CreateDataMaps.SUPERHEATED_BLAZE_BURNER_FUELS does not exist on
        // Forge 1.20.1 Create — superheated ("special") blaze burner fuel is the item tag
        // create:blaze_burner_fuel/special instead. Callers only use this as "> 0", so return the
        // furnace burn time (min 1000 ticks, Create's special-fuel constant) when tagged.
        if (AllTags.AllItemTags.BLAZE_BURNER_FUEL_SPECIAL.matches(stack)) {
            return Math.max(ForgeHooks.getBurnTime(stack, RecipeType.SMELTING), 1000);
        }
        return 0;
    }
}

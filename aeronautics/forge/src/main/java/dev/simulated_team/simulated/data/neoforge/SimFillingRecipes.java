package dev.simulated_team.simulated.data.neoforge;

import com.simibubi.create.AllItems;
import com.simibubi.create.AllTags;
import com.simibubi.create.api.data.recipe.FillingRecipeGen;
import dev.simulated_team.simulated.Simulated;
import dev.simulated_team.simulated.index.SimItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;

import java.util.concurrent.CompletableFuture;

public class SimFillingRecipes extends FillingRecipeGen {
    private final GeneratedRecipe HONEY_GLUE = this.create("honey_glue",
            b -> b.require(AllTags.forgeFluidTag("honey"), 500) // 1.20.1: forge Tags.Fluids has no HONEY
                  .require(AllItems.IRON_SHEET)
                  .output(SimItems.HONEY_GLUE));

    public SimFillingRecipes(final PackOutput output, final CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, Simulated.MOD_ID); // 1.20.1: Create recipe gens take (PackOutput, modid) - no registries future
    }

    @Override
    public String getName() {
        return "Simulated's Fantastic Filling Recipes";
    }

}

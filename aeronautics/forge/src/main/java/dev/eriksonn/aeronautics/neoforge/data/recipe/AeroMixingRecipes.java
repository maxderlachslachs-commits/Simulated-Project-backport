package dev.eriksonn.aeronautics.neoforge.data.recipe;

import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.index.AeroItems;
import dev.eriksonn.aeronautics.neoforge.index.AeroFluidsNeoForge;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.data.recipe.MixingRecipeGen;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
// 1.20.1: Forge's Tags.Fluids has no WATER entry — vanilla FluidTags.WATER instead.
import net.minecraft.tags.FluidTags;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

public class AeroMixingRecipes extends MixingRecipeGen {
	public AeroMixingRecipes(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, Aeronautics.MOD_ID); // 1.20.1: Create recipe gens take (PackOutput, modid) - no registries future
	}

	GeneratedRecipe LEVITITE_BLEND = create("levitite_blend", b -> b
			.require(AeroItems.ENDSTONE_POWDER)
			.require(AeroItems.ENDSTONE_POWDER)
			.require(AeroItems.ENDSTONE_POWDER)
			.require(AeroItems.ENDSTONE_POWDER)
			.require(AllItems.ZINC_NUGGET)
			.require(AllItems.ZINC_NUGGET)
			.require(FluidTags.WATER, 500)
			.output(AeroFluidsNeoForge.LEVITITE_BLEND.get(), 500)
			.requiresHeat(HeatCondition.HEATED)
	);

	@Override
	public @NotNull String getName() {
		return "Aero's Miraculous Mixing Recipes";
	}
}

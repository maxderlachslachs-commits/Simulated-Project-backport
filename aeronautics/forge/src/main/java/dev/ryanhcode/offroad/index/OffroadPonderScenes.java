package dev.ryanhcode.offroad.index;

import com.tterrag.registrate.util.entry.ItemProviderEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;
import dev.ryanhcode.offroad.content.ponder.scenes.BoreheadBearingScenes;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class OffroadPonderScenes {

    // 1.20.1: Registrate MC1.20's ItemProviderEntry has a single type parameter and no
    // DeferredHolder — key on RegistryEntry#getId (same shape as SimPonderScenes).
    public static void register(final PonderSceneRegistrationHelper<ResourceLocation> registry) {
        final PonderSceneRegistrationHelper<ItemProviderEntry<?>> helper = registry.withKeyFunction(RegistryEntry::getId);

        helper.forComponents(OffroadBlocks.BOREHEAD_BEARING_BLOCK, OffroadBlocks.ROCK_CUTTER_BLOCK)
                .addStoryBoard("borehead_bearing/intro", BoreheadBearingScenes::boreheadIntro)
                .addStoryBoard("borehead_bearing/excavating", BoreheadBearingScenes::boreheadExcavating)
                .addStoryBoard("borehead_bearing/efficiency", BoreheadBearingScenes::boreheadEfficiency);
    }

    // 1.20.1: the unused DeferredHolder-based offroadItemProvider helper was removed (no
    // DeferredHolder on Forge 1.20.1).
}

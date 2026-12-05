package dev.ryanhcode.offroad.neoforge.data;

import dev.ryanhcode.offroad.data.OffroadAdvancementTriggers;
import dev.ryanhcode.offroad.index.OffroadAdvancements;
import dev.ryanhcode.offroad.index.OffroadSoundEvents;
import dev.ryanhcode.offroad.index.OffroadTags;
import dev.ryanhcode.offroad.neoforge.index.OffroadSoundEventsNeoForge;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
// 1.20.1: net.neoforged event/registry classes -> net.minecraftforge equivalents.
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.registries.RegisterEvent;

import java.util.concurrent.CompletableFuture;

public class OffroadDatagen {

    // 1.20.1: GatherDataEvent#getMods() does not exist on Forge — the event already fires once
    // per mod container, so the "contains(MOD_ID)" gate is implicit.
    public static void gatherDataHighPriority(final GatherDataEvent event) {
        OffroadTags.addGenerators();
    }

    public static void gatherData(final GatherDataEvent event) {
        final DataGenerator generator = event.getGenerator();
        final PackOutput output = generator.getPackOutput();
        final CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

        generator.addProvider(event.includeServer(), new OffroadAdvancements(output, lookupProvider));
        // 1.20.1: event.addProvider(...) -> generator.addProvider(run, ...)
        generator.addProvider(event.includeClient(), OffroadSoundEvents.REGISTRY.getProvider(output));
    }

    public static void registerEvent(final RegisterEvent event) {
        event.register(Registries.SOUND_EVENT, OffroadSoundEventsNeoForge::register);

        // 1.20.1: BuiltInRegistries.TRIGGER_TYPES does not exist — advancement/trigger registration
        // moved to common setup, see registerAdvancements().
    }

    // 1.20.1: called from OffroadNeoForge's FMLCommonSetupEvent listener (enqueueWork).
    public static void registerAdvancements() {
        OffroadAdvancements.init();
        OffroadAdvancementTriggers.register();
    }
}

package dev.ryanhcode.offroad.neoforge.index;

import dev.ryanhcode.offroad.index.OffroadSoundEvents;
import com.simibubi.create.AllSoundEvents;
import net.minecraft.sounds.SoundEvent;
// 1.20.1: net.neoforged.neoforge.registries.RegisterEvent -> net.minecraftforge.registries.RegisterEvent.
import net.minecraftforge.registries.RegisterEvent;

public class OffroadSoundEventsNeoForge {

    public static void register(final RegisterEvent.RegisterHelper<SoundEvent> helper) {
        for (final AllSoundEvents.SoundEntry entry : OffroadSoundEvents.ALL.values())
            entry.register(helper);
    }

}

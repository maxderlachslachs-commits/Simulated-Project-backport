package dev.ryanhcode.offroad.data;

import dev.simulated_team.simulated.data.advancements.SimpleSimulatedTrigger;
import dev.simulated_team.simulated.data.advancements.SimulatedCriterionTriggerBase;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedList;
import java.util.List;

public class OffroadAdvancementTriggers {
	private static final List<SimulatedCriterionTriggerBase<?>> TRIGGERS = new LinkedList<>();

	public static SimpleSimulatedTrigger addSimple(final String modid, final String id) {
		// 1.20.1: ResourceLocation.fromNamespaceAndPath is 1.21+ — the constructor instead.
		return add(new SimpleSimulatedTrigger(new ResourceLocation(modid, id)));
	}

	private static <T extends SimulatedCriterionTriggerBase<?>> T add(final T instance) {
		TRIGGERS.add(instance);
		return instance;
	}

	public static void register() {
		// 1.20.1: criterion triggers register through the static CriteriaTriggers map, not a registry.
		TRIGGERS.forEach(CriteriaTriggers::register);
	}
}

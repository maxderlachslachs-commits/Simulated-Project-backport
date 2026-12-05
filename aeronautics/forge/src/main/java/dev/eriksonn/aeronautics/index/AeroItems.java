package dev.eriksonn.aeronautics.index;

import com.simibubi.create.AllItems;
import dev.simulated_team.simulated.registrate.SimulatedRegistrate;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.nullness.NonNullUnaryOperator;
import dev.eriksonn.aeronautics.Aeronautics;
import dev.eriksonn.aeronautics.content.components.Levitating;
import dev.eriksonn.aeronautics.content.items.AviatorsGogglesItem;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
// 1.20.1: music discs are RecordItems (no data-driven jukebox songs before 1.21).
import net.minecraft.world.item.RecordItem;

public class AeroItems {
	private static final SimulatedRegistrate REGISTRATE = Aeronautics.getRegistrate();

	public static final ItemEntry<AviatorsGogglesItem> AVIATORS_GOGGLES = REGISTRATE
					.item("aviators_goggles", AviatorsGogglesItem::new)
					.lang("Aviator's Goggles")
					.recipe((c, p) -> ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, c.get(), 1)
							.requires(AeroTags.ItemTags.LEATHERS)
							.requires(AllItems.GOGGLES)
							.unlockedBy("has_ingredient", RegistrateRecipeProvider.has(AllItems.GOGGLES))
							.save(p))
					.tag(AeroTags.ItemTags.ARMORS)
					.tag(AeroTags.ItemTags.HEAD_ARMOR)
					.tag(ItemTags.FREEZE_IMMUNE_WEARABLES)
					.register();

	// 1.20.1: data-driven jukebox songs (JukeboxSong / Item.Properties#jukeboxPlayable) are 1.21+;
	// music discs are RecordItems carrying the sound event directly. Values mirror
	// data/aeronautics/jukebox_song/cloud_skipper.json (comparator 12, 225 s -> 4500 ticks).
	public static ItemEntry<RecordItem> MUSIC_DISC_CLOUD_SKIPPER =
			REGISTRATE.item("music_disc_cloud_skipper",
							(Item.Properties p) -> new RecordItem(12, AeroSoundEvents.MUSIC_DISC_CLOUD_SKIPPER::event, p, 4500))
					.properties(p -> p
							.stacksTo(1)
							.rarity(Rarity.RARE)
					)
					// 1.20.1: Item.Properties#component does not exist; NBT-shim item default instead.
					.onRegister(item -> AeroDataComponents.LEVITATING.registerDefault(item, Levitating.DEFAULT))
					// 1.20.1: jukebox/creeper-drop/note logic keys off the vanilla tag, not only forge:music_discs.
					.tag(AeroTags.ItemTags.MUSIC_DISCS, ItemTags.MUSIC_DISCS)
					.lang("Music Disc")
					.register();

	public static ItemEntry<Item> ENDSTONE_POWDER = REGISTRATE.item("end_stone_powder", Item::new)
			// 1.20.1: Item.Properties#component does not exist; NBT-shim item default instead.
			.onRegister(item -> AeroDataComponents.LEVITATING.registerDefault(item, Levitating.END_STONE))
			.register();

	public static void init() {}
}

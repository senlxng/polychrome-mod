package dev.senlxng.skyblockmod.fishing;

import java.util.Locale;

/**
 * Sea creatures: the chat line Hypixel sends when you catch one (a distinctive part of it),
 * and whether it's rare. Pure Java. The lines are matched as "contains", so small wording
 * changes around them don't matter.
 */
public enum SeaCreature {
	// Water
	SQUID("Squid", "A Squid appeared", false),
	SEA_WALKER("Sea Walker", "You caught a Sea Walker", false),
	NIGHT_SQUID("Night Squid", "Pitch darkness reveals a Night Squid", false),
	SEA_GUARDIAN("Sea Guardian", "You stumbled upon a Sea Guardian", false),
	SEA_WITCH("Sea Witch", "disrupted the Sea Witch's brewing session", false),
	SEA_ARCHER("Sea Archer", "You reeled in a Sea Archer", false),
	RIDER_OF_THE_DEEP("Rider of the Deep", "The Rider of the Deep has emerged", false),
	CATFISH("Catfish", "Huh? A Catfish!", false),
	CARROT_KING("Carrot King", "It's the Carrot King!", true),
	SEA_LEECH("Sea Leech", "Gross! A Sea Leech!", false),
	GUARDIAN_DEFENDER("Guardian Defender", "You've discovered a Guardian Defender of the sea", false),
	DEEP_SEA_PROTECTOR("Deep Sea Protector", "You have awoken the Deep Sea Protector", false),
	WATER_HYDRA("Water Hydra", "The Water Hydra has come to test your strength", true),
	SEA_EMPEROR("The Sea Emperor", "The Sea Emperor arises from the depths", true),
	AGARIMOO("Agarimoo", "it's an Agarimoo", false),
	// Sharks (Fishing Festival)
	NURSE_SHARK("Nurse Shark", "you've caught a Nurse Shark", false),
	BLUE_SHARK("Blue Shark", "it's a Blue Shark", false),
	TIGER_SHARK("Tiger Shark", "the wild Tiger Shark", false),
	GREAT_WHITE_SHARK("Great White Shark", "a Great White Shark has tracked your scent", true),
	// Spooky
	SCARECROW("Scarecrow", "It's only a Scarecrow", false),
	NIGHTMARE("Nightmare", "you caught a Nightmare", false),
	WEREWOLF("Werewolf", "a Werewolf appears", false),
	PHANTOM_FISHER("Phantom Fisher", "Phantom Fisher has come to haunt you", true),
	GRIM_REAPER("Grim Reaper", "The manifestation of death himself", true),
	// Winter
	FROZEN_STEVE("Frozen Steve", "Frozen Steve fell into the pond long ago", false),
	FROSTY("Frosty", "It's a snowman! He looks harmless", false),
	GRINCH("Grinch", "The Grinch stole Jerry's Gifts", false),
	NUTCRACKER("Nutcracker", "You found a forgotten Nutcracker", false),
	YETI("Yeti", "What is this creature!?", true),
	REINDRAKE("Reindrake", "A Reindrake forms from the depths", true),
	// Lava
	MAGMA_SLUG("Magma Slug", "From beneath the lava appears a Magma Slug", false),
	MOOGMA("Moogma", "A Moogma appears", false),
	LAVA_LEECH("Lava Leech", "A small but fearsome Lava Leech emerges", false),
	PYROCLASTIC_WORM("Pyroclastic Worm", "a Pyroclastic Worm surfaces", false),
	LAVA_FLAME("Lava Flame", "A Lava Flame flies out from beneath the lava", false),
	FIRE_EEL("Fire Eel", "A Fire Eel slithers out from the depths", false),
	TAURUS("Taurus", "Taurus and his steed emerge", false),
	PLHLEGBLAST("Plhlegblast", "A Plhlegblast appeared", true),
	THUNDER("Thunder", "You hear a massive rumble as Thunder emerges", true),
	LORD_JAWBUS("Lord Jawbus", "Lord Jawbus has arrived", true);

	public static final SeaCreature[] VALUES = values();
	public static final String DOUBLE_HOOK = "It's a Double Hook!";

	public final String label;
	private final String line;
	public final boolean rare;

	SeaCreature(String label, String line, boolean rare) {
		this.label = label;
		this.line = line;
		this.rare = rare;
	}

	/** The creature a catch message is about, or null. */
	public static SeaCreature fromChat(String line) {
		for (SeaCreature c : VALUES) {
			if (line.contains(c.line)) {
				return c;
			}
		}
		return null;
	}

	/** The creature whose name is in a name tag ("[Lv45] Sea Walker 600❤"), or null. Longest name wins. */
	public static SeaCreature fromTag(String tag) {
		String t = tag.toLowerCase(Locale.ROOT);
		SeaCreature best = null;
		for (SeaCreature c : VALUES) {
			if (t.contains(c.label.toLowerCase(Locale.ROOT)) && (best == null || c.label.length() > best.label.length())) {
				best = c;
			}
		}
		return best;
	}
}

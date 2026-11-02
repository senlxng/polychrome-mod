package dev.senlxng.skyblockmod.fishing;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Crimson Isle trophy fish: how rare each is and what it needs. Catch message:
 * "TROPHY FISH! You caught a Steaming-Hot Flounder BRONZE." Pure Java.
 */
public enum TrophyFish {
	SULPHUR_SKITTER("Sulphur Skitter", "Common", "Within 8 blocks of Sulphur ore"),
	OBFUSCATED_1("Obfuscated 1", "Common", "Use Corrupted Bait"),
	STEAMING_HOT_FLOUNDER("Steaming-Hot Flounder", "Common", "Near a geyser in the Blazing Volcano"),
	GUSHER("Gusher", "Common", "7-16 seconds after a volcano eruption"),
	BLOBFISH("Blobfish", "Common", "Anywhere in Crimson Isle lava"),
	OBFUSCATED_2("Obfuscated 2", "Uncommon", "Use Obfuscated 1 as bait"),
	SLUGFISH("Slugfish", "Uncommon", "Bobber in the lava 20+ seconds"),
	FLYFISH("Flyfish", "Uncommon", "Fish from 8+ blocks above the lava, in the Blazing Volcano"),
	OBFUSCATED_3("Obfuscated 3", "Rare", "Use Obfuscated 2 as bait"),
	LAVA_HORSE("Lava Horse", "Rare", "Anywhere in Crimson Isle lava"),
	MANA_RAY("Mana Ray", "Rare", "Have 1,200+ mana"),
	VOLCANIC_STONEFISH("Volcanic Stonefish", "Rare", "In the Blazing Volcano"),
	VANILLE("Vanille", "Rare", "Use a Starter Lava Rod with no enchants"),
	SKELETON_FISH("Skeleton Fish", "Epic", "In the Burning Desert"),
	MOLDFIN("Moldfin", "Epic", "In the Mystic Marsh"),
	SOUL_FISH("Soul Fish", "Epic", "In the Stronghold"),
	KARATE_FISH("Karate Fish", "Epic", "In the Dojo's lava pools"),
	GOLDEN_FISH("Golden Fish", "Legendary", "Keep fishing a while without switching spots");

	public static final TrophyFish[] VALUES = values();
	public static final String[] TIERS = {"BRONZE", "SILVER", "GOLD", "DIAMOND"};
	private static final Pattern CATCH = Pattern.compile("TROPHY FISH! You caught an? (.+?) (BRONZE|SILVER|GOLD|DIAMOND)");

	public final String label;
	public final String rarity;
	public final String condition;

	TrophyFish(String label, String rarity, String condition) {
		this.label = label;
		this.rarity = rarity;
		this.condition = condition;
	}

	/** A catch: which fish and tier index (0 bronze .. 3 diamond). */
	public record Catch(TrophyFish fish, int tier) {
	}

	public static Catch fromChat(String line) {
		Matcher m = CATCH.matcher(line);
		if (!m.find()) {
			return null;
		}
		String name = m.group(1).toLowerCase(Locale.ROOT);
		for (TrophyFish f : VALUES) {
			if (f.label.toLowerCase(Locale.ROOT).equals(name)) {
				return new Catch(f, java.util.Arrays.asList(TIERS).indexOf(m.group(2)));
			}
		}
		return null;
	}
}

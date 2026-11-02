package dev.senlxng.skyblockmod.iteminfo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the parts of a SkyBlock item the Item Info module shows: stats from the lore text,
 * the item type from the rarity line, and the enchant summary / missing enchants from the
 * enchant levels Hypixel stores in custom data. Pure Java, never throws on odd input.
 */
public final class ItemInfo {
	/** One stat, e.g. label "Dmg", value "+260", colour code 'c'. */
	public record Stat(String label, String value, char color) {
	}

	/** One enchant on the item. {@code max} = at or above the highest level we know of. */
	public record Enchant(String id, String shortName, int level, boolean ultimate, boolean max) {
	}

	private record StatName(String label, char color) {
	}

	private static final Map<String, StatName> STATS = Map.ofEntries(
			Map.entry("Gear Score", new StatName("GS", 'd')),
			Map.entry("Damage", new StatName("Dmg", 'c')),
			Map.entry("Strength", new StatName("Str", 'c')),
			Map.entry("Crit Chance", new StatName("CC", '9')),
			Map.entry("Crit Damage", new StatName("CD", '9')),
			Map.entry("Bonus Attack Speed", new StatName("AS", 'e')),
			Map.entry("Attack Speed", new StatName("AS", 'e')),
			Map.entry("Ferocity", new StatName("Fero", 'c')),
			Map.entry("Intelligence", new StatName("Int", 'b')),
			Map.entry("Ability Damage", new StatName("AbDmg", 'c')),
			Map.entry("Health", new StatName("HP", 'c')),
			Map.entry("Defense", new StatName("Def", 'a')),
			Map.entry("True Defense", new StatName("TD", 'f')),
			Map.entry("Speed", new StatName("Spd", 'f')),
			Map.entry("Magic Find", new StatName("MF", 'b')),
			Map.entry("Pet Luck", new StatName("PL", 'd')),
			Map.entry("Sea Creature Chance", new StatName("SCC", '3')),
			Map.entry("Fishing Speed", new StatName("FishSpd", 'b')),
			Map.entry("Mining Speed", new StatName("MineSpd", '6')),
			Map.entry("Mining Fortune", new StatName("MineFtn", '6')),
			Map.entry("Farming Fortune", new StatName("FarmFtn", '6')),
			Map.entry("Foraging Fortune", new StatName("ForFtn", '6')),
			Map.entry("Pristine", new StatName("Prist", '5')),
			Map.entry("Health Regen", new StatName("Regen", 'c')),
			Map.entry("Vitality", new StatName("Vit", '4')),
			Map.entry("Mending", new StatName("Mend", 'a')),
			Map.entry("Swing Range", new StatName("Range", 'e')));

	/** "Damage: +260 (+20)" -> name "Damage", value "+260". Reforge/gem bonuses in brackets are ignored. */
	private static final Pattern STAT_LINE = Pattern.compile("^([A-Za-z ]+): ([+-]?\\d[\\d,]*(?:\\.\\d+)?)(%?)");
	/** Rarity word and what follows it, e.g. "LEGENDARY DUNGEON SWORD". VERY SPECIAL before SPECIAL. */
	private static final Pattern RARITY = Pattern.compile(
			"\\b(VERY SPECIAL|COMMON|UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|SPECIAL|ULTIMATE|ADMIN)\\b(.*)");
	/** Longer names first where one contains another. */
	private static final String[] TYPES = {"FISHING WEAPON", "FISHING ROD", "LONGSWORD", "SWORD", "BOW",
			"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "PICKAXE", "DRILL", "GAUNTLET", "HOE", "AXE",
			"SHOVEL", "WAND", "NECKLACE", "CLOAK", "BELT", "GLOVES", "BRACELET", "ACCESSORY"};
	private static final Pattern[] TYPE_PATTERNS = new Pattern[TYPES.length];

	static {
		for (int i = 0; i < TYPES.length; i++) {
			TYPE_PATTERNS[i] = Pattern.compile("\\b" + TYPES[i] + "\\b");
		}
	}

	private ItemInfo() {
	}

	/** Stats in the order they appear in the lore (plain text lines, no colour codes). */
	public static List<Stat> stats(List<String> lore) {
		List<Stat> out = new ArrayList<>();
		if (lore == null) {
			return out;
		}
		for (String line : lore) {
			if (line == null) {
				continue;
			}
			Matcher m = STAT_LINE.matcher(line.strip());
			if (!m.find()) {
				continue;
			}
			StatName name = STATS.get(m.group(1).strip());
			if (name == null) {
				continue;
			}
			String value = m.group(2);
			if (!value.startsWith("+") && !value.startsWith("-")) {
				value = "+" + value;
			}
			out.add(new Stat(name.label(), value + m.group(3), name.color()));
		}
		return out;
	}

	/**
	 * Item type ("SWORD", "FISHING ROD", ...) from the rarity line, which Hypixel puts at the
	 * bottom of the lore (e.g. "LEGENDARY DUNGEON SWORD"). Empty if there is none.
	 */
	public static String type(List<String> lore) {
		if (lore == null) {
			return "";
		}
		for (int i = lore.size() - 1; i >= 0; i--) {
			String line = lore.get(i);
			if (line == null) {
				continue;
			}
			Matcher m = RARITY.matcher(line);
			if (!m.find()) {
				continue;
			}
			String rest = m.group(2);
			for (int t = 0; t < TYPES.length; t++) {
				if (TYPE_PATTERNS[t].matcher(rest).find()) {
					return TYPES[t];
				}
			}
			return ""; // rarity line without a type we know (e.g. "RARE ACCESSORY"... or a material)
		}
		return "";
	}

	/** Enchants for display: ultimate first, then by short name. */
	public static List<Enchant> enchants(Map<String, Integer> levels, EnchantData data) {
		List<Enchant> out = new ArrayList<>(levels.size());
		for (Map.Entry<String, Integer> e : levels.entrySet()) {
			String id = e.getKey();
			int level = e.getValue() == null ? 0 : e.getValue();
			int max = data.maxLevel(id);
			out.add(new Enchant(id, data.shortName(id), level, isUltimate(id), max > 0 && level >= max));
		}
		out.sort(Comparator.comparing((Enchant en) -> !en.ultimate()).thenComparing(Enchant::shortName));
		return out;
	}

	/**
	 * Optimal enchant slots this item doesn't fill yet, as display names ("Sharp/Smite/Bane").
	 * Empty when the type has no list. Only checks presence, not level.
	 */
	public static List<String> missing(Map<String, Integer> levels, String type, EnchantData data) {
		List<String> out = new ArrayList<>();
		for (String[] slot : data.optimalFor(type)) {
			boolean filled = false;
			for (String alt : slot) {
				if (has(levels, alt)) {
					filled = true;
					break;
				}
			}
			if (!filled) {
				out.add(slotName(slot, data));
			}
		}
		return out;
	}

	private static boolean has(Map<String, Integer> levels, String alt) {
		if (alt.equals("ultimate")) {
			for (String id : levels.keySet()) {
				if (isUltimate(id)) {
					return true;
				}
			}
			return false;
		}
		if (alt.endsWith("*")) {
			String prefix = alt.substring(0, alt.length() - 1);
			for (String id : levels.keySet()) {
				if (id.startsWith(prefix)) {
					return true;
				}
			}
			return false;
		}
		return levels.containsKey(alt);
	}

	private static String slotName(String[] slot, EnchantData data) {
		StringBuilder b = new StringBuilder();
		for (String alt : slot) {
			if (!b.isEmpty()) {
				b.append('/');
			}
			if (alt.equals("ultimate")) {
				b.append("Ultimate");
			} else if (alt.endsWith("*")) {
				b.append(data.shortName(alt.substring(0, alt.length() - 1).replaceAll("_+$", "")));
			} else {
				b.append(data.shortName(alt));
			}
		}
		return b.toString();
	}

	public static boolean isUltimate(String id) {
		return id.startsWith("ultimate_");
	}
}

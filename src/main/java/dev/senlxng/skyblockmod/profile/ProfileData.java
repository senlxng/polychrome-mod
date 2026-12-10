package dev.senlxng.skyblockmod.profile;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.senlxng.skyblockmod.dungeon.Catacombs;
import dev.senlxng.skyblockmod.dungeon.Gear;
import dev.senlxng.skyblockmod.pets.PetLevels;
import dev.senlxng.skyblockmod.skyblock.Skill;
import dev.senlxng.skyblockmod.slayer.SlayerType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One player's SkyBlock profile, read from Hypixel's {@code /v2/skyblock/profiles} answer (+ the
 * {@code /v2/player} answer for the name). Pure Java: anything missing stays NaN / empty / null,
 * nothing throws. Parts the player hid in their API settings are flagged ({@link #inventoryHidden},
 * {@link #skillsHidden}, {@link #bankHidden}).
 */
public final class ProfileData {
	/** A profile the player has: Hypixel's id, the fruit name ("Apple"), its mode ("ironman", "" = normal). */
	public record Ref(String id, String cuteName, String mode, boolean selected) {
	}

	public record Pet(String type, String tier, int level, boolean active, String heldItem, double exp) {
		/** "Golden Dragon" */
		public String displayName() {
			return words(type);
		}
	}

	public record Slayer(SlayerType type, long xp, int level) {
	}

	public String name = "";
	public String uuid = "";
	public final List<Ref> profiles = new ArrayList<>();
	/** The profile shown. */
	public Ref profile;

	public final Map<Skill, Double> skills = new EnumMap<>(Skill.class);
	public boolean skillsHidden = true;
	/** Average of the "real" skills (not Runecrafting / Social), fractional. */
	public double skillAverage = Double.NaN;
	public double skyblockLevel = Double.NaN;
	public int fairySouls = -1;

	public double cataLevel = Double.NaN;
	public final Map<String, Double> classes = new LinkedHashMap<>();
	public String selectedClass = "";
	public long secrets = -1;

	public final List<Slayer> slayers = new ArrayList<>();
	public int hotmLevel = -1;
	public long mithrilPowder = -1;
	public long gemstonePowder = -1;
	public long glacitePowder = -1;

	public double purse = Double.NaN;
	public double bank = Double.NaN;
	public double personalBank = Double.NaN;
	public boolean bankHidden = true;

	/** Boots, leggings, chestplate, helmet (Hypixel's order); null slots for empty. */
	public final List<Gear.Item> armor = new ArrayList<>();
	/** Necklace, cloak, belt, gloves. */
	public final List<Gear.Item> equipment = new ArrayList<>();
	/** Hotbar first (slots 0-8), then the rest of the inventory. */
	public final List<Gear.Item> inventory = new ArrayList<>();
	public final List<Gear.Item> accessories = new ArrayList<>();
	public final List<Pet> pets = new ArrayList<>();
	public boolean inventoryHidden = true;

	/** Collection id ("WHEAT", "MITHRIL_ORE") -> amount, biggest first. Empty when the API hides it. */
	public final Map<String, Long> collections = new LinkedHashMap<>();
	/** Minion type ("WHEAT") -> highest tier crafted, A-Z. */
	public final Map<String, Integer> minions = new java.util.TreeMap<>();
	/** Unique minion tiers crafted (each "WHEAT_3" counts once). */
	public int uniqueMinions;
	/** Bestiary mob id ("zombie_1") -> kills, biggest first. */
	public final Map<String, Long> bestiary = new LinkedHashMap<>();
	public long bestiaryTotal;

	private ProfileData() {
	}

	/** SkyBlock skill names in the API: SKILL_MINING etc. */
	private static final Skill[] AVERAGE = {Skill.FARMING, Skill.MINING, Skill.COMBAT, Skill.FORAGING, Skill.FISHING,
			Skill.ENCHANTING, Skill.ALCHEMY, Skill.CARPENTRY, Skill.TAMING};

	/** Cumulative slayer XP per level (level 1 at the first number). */
	private static final long[] SLAYER_ZOMBIE = {5, 15, 200, 1_000, 5_000, 20_000, 100_000, 400_000, 1_000_000};
	private static final long[] SLAYER_SPIDER = {5, 25, 200, 1_000, 5_000, 20_000, 100_000, 400_000, 1_000_000};
	private static final long[] SLAYER_OTHER = {10, 30, 250, 1_500, 5_000, 20_000, 100_000, 400_000, 1_000_000};
	private static final long[] SLAYER_VAMPIRE = {20, 75, 240, 840, 2_400};
	/** Cumulative Heart of the Mountain XP for levels 2..10. */
	private static final long[] HOTM = {3_000, 12_000, 37_000, 97_000, 197_000, 347_000, 557_000, 847_000, 1_247_000};

	/**
	 * @param profilesJson the {@code /v2/skyblock/profiles} body
	 * @param uuid         the player's UUID without dashes
	 * @param profileId    which profile to show; null = the one the player has selected
	 */
	public static ProfileData parse(String name, String uuid, String playerJson, String profilesJson, String profileId) {
		ProfileData d = new ProfileData();
		d.name = name == null ? "" : name;
		d.uuid = uuid == null ? "" : uuid;
		try {
			if (playerJson != null) {
				JsonObject p = obj(JsonParser.parseString(playerJson).getAsJsonObject(), "player");
				if (p != null) {
					String display = str(p, "displayname");
					if (!display.isEmpty()) {
						d.name = display;
					}
					JsonObject ach = obj(p, "achievements");
					if (ach != null && ach.has("skyblock_treasure_hunter")) {
						d.secrets = ach.get("skyblock_treasure_hunter").getAsLong();
					}
				}
			}
		} catch (RuntimeException e) {
			// keep going without it
		}
		if (profilesJson == null) {
			return d;
		}
		JsonObject chosen = null;
		try {
			JsonArray arr = JsonParser.parseString(profilesJson).getAsJsonObject().getAsJsonArray("profiles");
			if (arr == null) {
				return d;
			}
			for (JsonElement el : arr) {
				JsonObject prof = el.getAsJsonObject();
				Ref r = new Ref(str(prof, "profile_id"), str(prof, "cute_name"), str(prof, "game_mode"),
						prof.has("selected") && prof.get("selected").getAsBoolean());
				d.profiles.add(r);
				boolean pick = profileId == null ? r.selected : r.id.equals(profileId);
				if (pick && chosen == null) {
					chosen = prof;
					d.profile = r;
				}
			}
			if (chosen == null && !d.profiles.isEmpty()) { // nothing selected: take the first
				chosen = arr.get(0).getAsJsonObject();
				d.profile = d.profiles.get(0);
			}
		} catch (RuntimeException e) {
			return d;
		}
		if (chosen == null) {
			return d;
		}
		JsonObject members = obj(chosen, "members");
		JsonObject m = members == null ? null : obj(members, d.uuid);
		if (m == null) {
			return d;
		}
		d.readMember(m);
		try {
			JsonObject banking = obj(chosen, "banking");
			if (banking != null && banking.has("balance")) {
				d.bank = banking.get("balance").getAsDouble();
				d.bankHidden = false;
			}
		} catch (RuntimeException e) {
			// hidden
		}
		return d;
	}

	private void readMember(JsonObject m) {
		try {
			JsonObject exp = obj(obj(m, "player_data"), "experience");
			if (exp != null) {
				for (Skill s : Skill.VALUES) {
					JsonElement x = exp.get("SKILL_" + s.name());
					if (x != null) {
						skills.put(s, skillLevel(s, x.getAsDouble()));
						skillsHidden = false;
					}
				}
				if (!skillsHidden) {
					double sum = 0;
					for (Skill s : AVERAGE) {
						sum += Math.floor(skills.getOrDefault(s, 0.0));
					}
					skillAverage = sum / AVERAGE.length;
				}
			}
		} catch (RuntimeException e) {
			// keep going
		}
		try {
			JsonObject lev = obj(m, "leveling");
			if (lev != null && lev.has("experience")) {
				skyblockLevel = lev.get("experience").getAsDouble() / 100.0;
			}
			JsonObject fs = obj(m, "fairy_soul");
			if (fs != null && fs.has("total_collected")) {
				fairySouls = fs.get("total_collected").getAsInt();
			}
		} catch (RuntimeException e) {
			// keep going
		}
		try {
			JsonObject dungeons = obj(m, "dungeons");
			JsonObject cata = obj(obj(dungeons, "dungeon_types"), "catacombs");
			if (cata != null && cata.has("experience")) {
				cataLevel = Catacombs.level(cata.get("experience").getAsDouble());
			}
			JsonObject cls = obj(dungeons, "player_classes");
			if (cls != null) {
				for (String c : new String[] {"healer", "mage", "berserk", "archer", "tank"}) {
					JsonObject o = obj(cls, c);
					classes.put(words(c), o != null && o.has("experience") ? Catacombs.level(o.get("experience").getAsDouble()) : 0.0);
				}
			}
			selectedClass = words(str(dungeons, "selected_dungeon_class"));
		} catch (RuntimeException e) {
			// keep going
		}
		try {
			JsonObject bosses = obj(obj(m, "slayer"), "slayer_bosses");
			if (bosses != null) {
				for (SlayerType t : SlayerType.VALUES) {
					JsonObject b = obj(bosses, t.name().toLowerCase(Locale.ROOT));
					long xp = b != null && b.has("xp") ? b.get("xp").getAsLong() : 0;
					slayers.add(new Slayer(t, xp, slayerLevel(t, xp)));
				}
			}
		} catch (RuntimeException e) {
			// keep going
		}
		try {
			JsonObject tree = obj(m, "skill_tree");
			JsonObject core = obj(m, "mining_core");
			double hx = Double.NaN;
			if (tree != null && obj(tree, "experience") != null && obj(tree, "experience").has("mining")) {
				hx = obj(tree, "experience").get("mining").getAsDouble();
			} else if (core != null && core.has("experience")) {
				hx = core.get("experience").getAsDouble();
			}
			if (!Double.isNaN(hx)) {
				hotmLevel = hotmLevel(hx);
			}
			if (core != null) {
				mithrilPowder = powder(core, "mithril");
				gemstonePowder = powder(core, "gemstone");
				glacitePowder = powder(core, "glacite");
			}
		} catch (RuntimeException e) {
			// keep going
		}
		try {
			JsonObject cur = obj(m, "currencies");
			if (cur != null && cur.has("coin_purse")) {
				purse = cur.get("coin_purse").getAsDouble();
			} else if (m.has("coin_purse")) {
				purse = m.get("coin_purse").getAsDouble();
			}
			JsonObject prof = obj(m, "profile");
			if (prof != null && prof.has("bank_account")) {
				personalBank = prof.get("bank_account").getAsDouble();
			}
		} catch (RuntimeException e) {
			// keep going
		}
		try {
			JsonObject inv = obj(m, "inventory");
			if (inv != null) {
				readItems(inv, "inv_armor", armor);
				readItems(inv, "equipment_contents", equipment);
				readItems(inv, "inv_contents", inventory);
				readItems(obj(inv, "bag_contents"), "talisman_bag", accessories);
				accessories.removeIf(java.util.Objects::isNull);
			}
		} catch (RuntimeException e) {
			// keep going
		}
		try {
			JsonObject col = obj(m, "collection");
			if (col != null) {
				List<Map.Entry<String, Long>> l = new ArrayList<>();
				for (Map.Entry<String, JsonElement> e : col.entrySet()) {
					if (e.getValue().isJsonPrimitive()) {
						l.add(Map.entry(e.getKey(), e.getValue().getAsLong()));
					}
				}
				l.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
				for (Map.Entry<String, Long> e : l) {
					collections.put(e.getKey(), e.getValue());
				}
			}
		} catch (RuntimeException e) {
			// keep going
		}
		try {
			JsonObject pdata = obj(m, "player_data");
			JsonArray gens = pdata != null && pdata.has("crafted_generators") ? pdata.getAsJsonArray("crafted_generators") : null;
			if (gens != null) {
				java.util.Set<String> seen = new java.util.HashSet<>();
				for (JsonElement el : gens) {
					String g = el.getAsString();
					int us = g.lastIndexOf('_');
					if (us <= 0 || !seen.add(g)) {
						continue;
					}
					try {
						int tier = Integer.parseInt(g.substring(us + 1));
						minions.merge(g.substring(0, us), tier, Math::max);
					} catch (NumberFormatException ignored) {
						// not "TYPE_N"
					}
				}
				uniqueMinions = seen.size();
			}
		} catch (RuntimeException e) {
			// keep going
		}
		try {
			JsonObject kills = obj(obj(m, "bestiary"), "kills");
			if (kills != null) {
				List<Map.Entry<String, Long>> l = new ArrayList<>();
				for (Map.Entry<String, JsonElement> e : kills.entrySet()) {
					if (e.getValue().isJsonPrimitive() && !e.getKey().equals("last_killed_mob")) {
						try {
							long k = e.getValue().getAsLong();
							l.add(Map.entry(e.getKey(), k));
							bestiaryTotal += k;
						} catch (NumberFormatException ignored) {
							// not a number
						}
					}
				}
				l.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
				for (Map.Entry<String, Long> e : l) {
					bestiary.put(e.getKey(), e.getValue());
				}
			}
		} catch (RuntimeException e) {
			// keep going
		}
		try {
			JsonObject pd = obj(m, "pets_data");
			JsonArray arr = pd != null && pd.has("pets") ? pd.getAsJsonArray("pets") : null;
			if (arr != null) {
				for (JsonElement el : arr) {
					JsonObject p = el.getAsJsonObject();
					String type = str(p, "type");
					String tier = str(p, "tier");
					double ex = p.has("exp") ? p.get("exp").getAsDouble() : 0;
					int rarity = PetLevels.rarityIndex(tier);
					int level = rarity < 0 ? 1 : (int) PetLevels.fromTotal(ex, rarity, PetLevels.maxLevel(type))[0];
					pets.add(new Pet(type, tier, level, p.has("active") && p.get("active").getAsBoolean(),
							str(p, "heldItem"), ex));
				}
				// Active first, then by rarity and level
				pets.sort((a, b) -> a.active != b.active ? (a.active ? -1 : 1)
						: PetLevels.rarityIndex(b.tier) != PetLevels.rarityIndex(a.tier)
						? PetLevels.rarityIndex(b.tier) - PetLevels.rarityIndex(a.tier)
						: b.level - a.level);
			}
		} catch (RuntimeException e) {
			// keep going
		}
	}

	/**
	 * Rough net worth: coins + what the visible items sell for ({@code price} by SkyBlock id,
	 * NaN/0 = unknown, counted as 0). Pets, storage and wardrobe aren't in it.
	 * [coins, items, total].
	 */
	public double[] netWorth(java.util.function.ToDoubleFunction<String> price) {
		double coins = nz(purse) + nz(bank) + nz(personalBank);
		double items = 0;
		for (List<Gear.Item> list : List.of(armor, equipment, inventory, accessories)) {
			for (Gear.Item it : list) {
				if (it != null && !it.id().isEmpty()) {
					items += nz(price.applyAsDouble(it.id())) * it.count();
				}
			}
		}
		return new double[] {coins, items, coins + items};
	}

	private static double nz(double v) {
		return Double.isNaN(v) || v < 0 ? 0 : v;
	}

	private void readItems(JsonObject inv, String key, List<Gear.Item> out) {
		if (inv == null) {
			return;
		}
		JsonObject o = obj(inv, key);
		if (o == null || !o.has("data")) {
			return;
		}
		try {
			out.addAll(Gear.items(o.get("data").getAsString()));
			inventoryHidden = false;
		} catch (java.io.IOException | RuntimeException e) {
			// bad blob
		}
	}

	private static long powder(JsonObject core, String kind) {
		String a = "powder_" + kind;
		String b = "powder_spent_" + kind;
		if (!core.has(a)) {
			return -1;
		}
		return core.get(a).getAsLong() + (core.has(b) ? core.get(b).getAsLong() : 0);
	}

	/** Fractional skill level from total XP (e.g. 42.5), capped at the skill's max level. */
	public static double skillLevel(Skill s, double xp) {
		int level = 0;
		double left = xp;
		while (level < s.maxLevel) {
			long need = s.xpToNext(level);
			if (need <= 0 || left < need) {
				return level + (need > 0 ? left / need : 0);
			}
			left -= need;
			level++;
		}
		return level;
	}

	public static int slayerLevel(SlayerType t, long xp) {
		long[] table = switch (t) {
			case ZOMBIE -> SLAYER_ZOMBIE;
			case SPIDER -> SLAYER_SPIDER;
			case VAMPIRE -> SLAYER_VAMPIRE;
			default -> SLAYER_OTHER;
		};
		int level = 0;
		while (level < table.length && xp >= table[level]) {
			level++;
		}
		return level;
	}

	public static int hotmLevel(double xp) {
		int level = 1;
		while (level - 1 < HOTM.length && xp >= HOTM[level - 1]) {
			level++;
		}
		return level;
	}

	/** "golden_dragon" / "GOLDEN_DRAGON" -> "Golden Dragon". */
	public static String words(String raw) {
		if (raw == null || raw.isEmpty()) {
			return "";
		}
		StringBuilder b = new StringBuilder();
		for (String w : raw.toLowerCase(Locale.ROOT).split("_")) {
			if (w.isEmpty()) {
				continue;
			}
			if (b.length() > 0) {
				b.append(' ');
			}
			b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
		}
		return b.toString();
	}

	private static JsonObject obj(JsonObject o, String key) {
		if (o == null) {
			return null;
		}
		JsonElement e = o.get(key);
		return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
	}

	private static String str(JsonObject o, String key) {
		if (o == null) {
			return "";
		}
		JsonElement e = o.get(key);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
	}
}

package dev.senlxng.skyblockmod.slayer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Slayer numbers per boss type, for this session and all time: bosses killed, slayer XP,
 * drops (count and value), coins spent on quests, and active time (only while a quest runs,
 * so breaks don't drag the per-hour numbers down). Pure Java; prices come in as a function.
 *
 * <p>Fed with the current quest from the scoreboard ({@link #tick}) and chat lines
 * ({@link #onChat}). Chat formats are from known Hypixel text.
 */
public final class SlayerTracker {
	/** Numbers for one boss type. */
	public static final class Stats {
		public int kills;
		public int fails;
		public long xp;
		public long cost;
		public double dropValue;
		public int dropCount;
		public long activeMs;
		/** Drop name -> count, in the order first seen. */
		public final Map<String, Integer> drops = new LinkedHashMap<>();
		/** Drop name -> value of all of them so far. */
		public final Map<String, Double> dropValues = new LinkedHashMap<>();

		public double profit() {
			return dropValue - cost;
		}

		public double perHour(double v) {
			return activeMs < 60_000 ? Double.NaN : v * 3_600_000.0 / activeMs; // need a minute of data
		}

		JsonObject toJson() {
			JsonObject j = new JsonObject();
			j.addProperty("kills", kills);
			j.addProperty("fails", fails);
			j.addProperty("xp", xp);
			j.addProperty("cost", cost);
			j.addProperty("dropValue", dropValue);
			j.addProperty("dropCount", dropCount);
			j.addProperty("activeMs", activeMs);
			JsonObject d = new JsonObject();
			drops.forEach((k, v) -> {
				JsonObject e = new JsonObject();
				e.addProperty("count", v);
				e.addProperty("value", dropValues.getOrDefault(k, 0.0));
				d.add(k, e);
			});
			j.add("drops", d);
			return j;
		}

		static Stats fromJson(JsonObject j) {
			Stats s = new Stats();
			s.kills = getInt(j, "kills");
			s.fails = getInt(j, "fails");
			s.xp = getLong(j, "xp");
			s.cost = getLong(j, "cost");
			s.dropValue = j.has("dropValue") ? j.get("dropValue").getAsDouble() : 0;
			s.dropCount = getInt(j, "dropCount");
			s.activeMs = getLong(j, "activeMs");
			if (j.has("drops") && j.get("drops").isJsonObject()) {
				for (Map.Entry<String, JsonElement> e : j.getAsJsonObject("drops").entrySet()) {
					if (e.getValue().isJsonObject()) {
						JsonObject d = e.getValue().getAsJsonObject();
						s.drops.put(e.getKey(), getInt(d, "count"));
						s.dropValues.put(e.getKey(), d.has("value") ? d.get("value").getAsDouble() : 0);
					}
				}
			}
			return s;
		}
	}

	/** "RARE DROP! (Foul Flesh) (+213% ✯ Magic Find)" and the other rarity words; count optional. */
	private static final Pattern DROP = Pattern.compile(
			"^(?:RARE|VERY RARE|CRAZY RARE|INSANE|INCREDIBLY RARE|PRAY RNGESUS|RNGESUS) DROP!\\s+"
					+ "(?:\\((?:([\\d,]+)x )?(.+?)\\)|(?:([\\d,]+)x )?(.+?))(?:\\s+\\(\\+[\\d,]+% ✯ Magic Find\\))?$");
	/** "Zombie Slayer LVL 6 - Next LVL in 50,000 XP!" after a quest (or "LVL 9 - LVL MAXED OUT!"). */
	private static final Pattern LEVEL = Pattern.compile(
			"(Zombie|Spider|Wolf|Enderman|Blaze|Vampire) Slayer LVL (\\d+) - (?:Next LVL in ([\\d,]+) XP|LVL MAXED OUT)");
	/** Drops still count for a minute after the quest ends (the boss's loot comes after "complete"). */
	private static final long DROP_GRACE_MS = 60_000;

	private final Map<SlayerType, Stats> session = new EnumMap<>(SlayerType.class);
	private final Map<SlayerType, Stats> total = new EnumMap<>(SlayerType.class);
	/** The quest the scoreboard showed last (kept after it disappears, for the "complete" line). */
	private SlayerType.Quest lastQuest;
	private long lastQuestSeenAt = Long.MIN_VALUE / 2;
	private long lastActivityAt = Long.MIN_VALUE / 2;
	private int version;
	/** Per type: slayer level and XP to the next one (-1 = unknown, 0 = maxed), from chat. */
	private final int[] level = new int[SlayerType.VALUES.length];
	private final long[] toNext = new long[SlayerType.VALUES.length];

	{
		java.util.Arrays.fill(level, -1);
		java.util.Arrays.fill(toNext, -1);
	}

	/**
	 * Call regularly with the scoreboard's slayer line ("" when none) and the time passed.
	 * Active time counts while a quest is on the scoreboard.
	 */
	public void tick(String slayerLine, long now, long dtMs) {
		SlayerType.Quest q = SlayerType.parse(slayerLine);
		if (q == null) {
			return;
		}
		lastQuest = q;
		lastQuestSeenAt = now;
		if (dtMs > 0 && dtMs < 10_000) { // a long gap (game paused, lag) isn't playing time
			stats(session, q.type()).activeMs += dtMs;
			stats(total, q.type()).activeMs += dtMs;
		}
	}

	/** Applies one chat line. {@code price} gives a drop's value from its name. True if anything changed. */
	public boolean onChat(String rawLine, long now, ToDoubleFunction<String> price) {
		String line = TextUtil.clean(rawLine);
		Matcher lv = LEVEL.matcher(line);
		if (lv.find()) {
			SlayerType t = switch (lv.group(1)) {
				case "Zombie" -> SlayerType.ZOMBIE;
				case "Spider" -> SlayerType.SPIDER;
				case "Wolf" -> SlayerType.WOLF;
				case "Enderman" -> SlayerType.ENDERMAN;
				case "Blaze" -> SlayerType.BLAZE;
				default -> SlayerType.VAMPIRE;
			};
			level[t.ordinal()] = Integer.parseInt(lv.group(2));
			toNext[t.ordinal()] = lv.group(3) == null ? 0 : (long) TextUtil.parseNumber(lv.group(3), 0);
			return changed();
		}
		if (lastQuest == null) {
			return false;
		}
		SlayerType type = lastQuest.type();
		if (line.contains("SLAYER QUEST COMPLETE")) {
			for (Map<SlayerType, Stats> m : bothMaps()) {
				Stats s = stats(m, type);
				s.kills++;
				s.xp += type.xp(lastQuest.tier());
				s.cost += type.cost(lastQuest.tier());
			}
			lastActivityAt = now;
			return changed();
		}
		if (line.contains("SLAYER QUEST FAILED")) {
			for (Map<SlayerType, Stats> m : bothMaps()) {
				Stats s = stats(m, type);
				s.fails++;
				s.cost += type.cost(lastQuest.tier()); // the quest was paid for anyway
			}
			lastActivityAt = now;
			return changed();
		}
		Matcher m = DROP.matcher(line);
		if (m.find() && now - lastQuestSeenAt <= DROP_GRACE_MS) {
			String countText = m.group(1) != null ? m.group(1) : m.group(3);
			String name = (m.group(2) != null ? m.group(2) : m.group(4)).strip();
			int count = countText == null ? 1 : Math.max(1, (int) TextUtil.parseNumber(countText, 0));
			double each = price.applyAsDouble(name);
			double value = Double.isNaN(each) ? 0 : each * count;
			for (Map<SlayerType, Stats> map : bothMaps()) {
				Stats s = stats(map, type);
				s.dropCount += count;
				s.dropValue += value;
				s.drops.merge(name, count, Integer::sum);
				s.dropValues.merge(name, value, Double::sum);
			}
			lastActivityAt = now;
			return changed();
		}
		return false;
	}

	@SuppressWarnings("unchecked")
	private Map<SlayerType, Stats>[] bothMaps() {
		return new Map[] {session, total};
	}

	private static Stats stats(Map<SlayerType, Stats> m, SlayerType t) {
		return m.computeIfAbsent(t, k -> new Stats());
	}

	private boolean changed() {
		version++;
		return true;
	}

	// ------------------------------------------------------------------ reading

	/** Slayer level of a type from chat, or -1 if not seen yet. */
	public int level(SlayerType t) {
		return level[t.ordinal()];
	}

	/** XP to the next slayer level (0 = maxed), or -1 if not seen yet. */
	public long toNextLevel(SlayerType t) {
		return toNext[t.ordinal()];
	}

	/** The boss type to show: the current or most recent quest, or null if none yet. */
	public SlayerType currentType() {
		return lastQuest == null ? null : lastQuest.type();
	}

	public SlayerType.Quest lastQuest() {
		return lastQuest;
	}

	/** Session or all-time numbers for a type (empty numbers if nothing yet). */
	public Stats stats(SlayerType type, boolean allTime) {
		Stats s = (allTime ? total : session).get(type);
		return s == null ? new Stats() : s;
	}

	/** Last time a quest was on the scoreboard or something was counted. */
	public long lastActive() {
		return Math.max(lastQuestSeenAt, lastActivityAt);
	}

	public int version() {
		return version;
	}

	public void resetSession() {
		session.clear();
		version++;
	}

	public void resetAll() {
		session.clear();
		total.clear();
		version++;
	}

	// ------------------------------------------------------------------ saving (all-time only)

	public JsonObject toJson() {
		JsonObject j = new JsonObject();
		total.forEach((t, s) -> j.add(t.name(), s.toJson()));
		return j;
	}

	public void fromJson(JsonObject j) {
		total.clear();
		if (j == null) {
			return;
		}
		for (SlayerType t : SlayerType.VALUES) {
			if (j.has(t.name()) && j.get(t.name()).isJsonObject()) {
				try {
					total.put(t, Stats.fromJson(j.getAsJsonObject(t.name())));
				} catch (RuntimeException ignored) {
					// broken entry: start that type fresh
				}
			}
		}
		version++;
	}

	private static int getInt(JsonObject j, String k) {
		return j.has(k) ? j.get(k).getAsInt() : 0;
	}

	private static long getLong(JsonObject j, String k) {
		return j.has(k) ? j.get(k).getAsLong() : 0;
	}
}

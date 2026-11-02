package dev.senlxng.skyblockmod.dungeon;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What happened in the current dungeon run, shared by the Dungeon Map, Dungeon Secrets and
 * Run Profit modules: secrets found/total per room (from Hypixel's action bar), loot value
 * picked up per room, secret spots already collected, and the reward chests looked at.
 * Rooms are keyed by their first cell's index on the map (stable while the map fills in).
 * Game thread only.
 */
public final class DungeonRun {
	public static final DungeonRun CURRENT = new DungeonRun();
	private static final int CELLS = DungeonMap.MAX_CELLS * DungeonMap.MAX_CELLS;
	/** "3/7 Secrets" in the action bar (Hypixel shows the room you're in). */
	private static final Pattern SECRETS = Pattern.compile("(\\d+)/(\\d+) Secrets");

	/** A reward chest: its name, what's inside is worth, and what opening it costs. */
	public record Chest(String name, double value, double cost, int items) {
		public double profit() {
			return value - cost;
		}
	}

	private final int[] found = new int[CELLS];
	private final int[] total = new int[CELLS];
	private final double[] loot = new double[CELLS];
	private final List<int[]> collected = new ArrayList<>();
	private final Map<String, Chest> chests = new LinkedHashMap<>();
	private long chestsSeenAt;
	private int version;

	private DungeonRun() {
		reset();
	}

	public void reset() {
		Arrays.fill(found, -1);
		Arrays.fill(total, -1);
		Arrays.fill(loot, 0);
		collected.clear();
		chests.clear();
		version++;
	}

	public int version() {
		return version;
	}

	/** Reads "x/y Secrets" from an action bar text; null if it isn't there. */
	public static int[] parseSecrets(String plainActionBar) {
		if (plainActionBar == null) {
			return null;
		}
		Matcher m = SECRETS.matcher(plainActionBar);
		return m.find() ? new int[] {Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))} : null;
	}

	/**
	 * New secret count for a room. Returns how many secrets were just found (0 the first
	 * time we see the room or when nothing changed).
	 */
	public int setSecrets(int room, int f, int t) {
		if (room < 0 || room >= CELLS) {
			return 0;
		}
		int before = found[room];
		found[room] = f;
		total[room] = t;
		if (before != f) {
			version++;
		}
		return before >= 0 && f > before ? f - before : 0;
	}

	public int found(int room) {
		return room >= 0 && room < CELLS ? found[room] : -1;
	}

	public int total(int room) {
		return room >= 0 && room < CELLS ? total[room] : -1;
	}

	public void addLoot(int room, double value) {
		if (room >= 0 && room < CELLS && value > 0) {
			loot[room] += value;
			version++;
		}
	}

	public double loot(int room) {
		return room >= 0 && room < CELLS ? loot[room] : 0;
	}

	public double totalLoot() {
		double s = 0;
		for (double v : loot) {
			s += v;
		}
		return s;
	}

	/** Marks a secret spot as collected this run (its marker goes away). */
	public void collect(int x, int y, int z) {
		if (!isCollected(x, y, z) && collected.size() < 200) {
			collected.add(new int[] {x, y, z});
			version++;
		}
	}

	public boolean isCollected(int x, int y, int z) {
		for (int[] c : collected) {
			int dx = c[0] - x;
			int dy = c[1] - y;
			int dz = c[2] - z;
			if (dx * dx + dy * dy + dz * dz <= 2) {
				return true;
			}
		}
		return false;
	}

	public void putChest(Chest c, long now) {
		Chest old = chests.put(c.name(), c);
		chestsSeenAt = now;
		if (!c.equals(old)) {
			version++;
		}
	}

	public List<Chest> chests() {
		return new ArrayList<>(chests.values());
	}

	public long chestsSeenAt() {
		return chestsSeenAt;
	}

	/** The chest worth opening most (highest profit), or null. */
	public Chest bestChest() {
		Chest best = null;
		for (Chest c : chests.values()) {
			if (best == null || c.profit() > best.profit()) {
				best = c;
			}
		}
		return best;
	}

	/** The room key of a cell: the smallest cell index in the same room (or the cell itself). */
	public static int roomKey(DungeonMap.Layout l, int cx, int cy) {
		if (l == null || cx < 0 || cy < 0 || cx >= l.cols || cy >= l.rows) {
			return -1;
		}
		int i = l.index(cx, cy);
		int g = l.group[i];
		if (g < 0) {
			return i;
		}
		for (int j = 0; j < l.group.length; j++) {
			if (l.group[j] == g) {
				return j;
			}
		}
		return i;
	}
}

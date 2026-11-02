package dev.senlxng.skyblockmod.dungeon;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Secret spots Polychrome has learned, per room cell. Built up while playing (nothing is
 * copied from other mods): when the room's secret count goes up, the spot is saved in the
 * cell's own turn-0 frame, so it lands right in later runs whichever way the room is turned.
 * Pure Java (plus Gson for saving).
 */
public final class SecretStore {
	public enum Kind {
		CHEST("Chest"), LEVER("Lever"), ESSENCE("Essence"), ITEM("Item / bat");

		public final String label;

		Kind(String label) {
			this.label = label;
		}
	}

	/** A secret, as an offset from the cell's middle in the turn-0 frame (y is absolute). */
	public record Secret(Kind kind, int dx, int y, int dz) {
	}

	/** One recognised cell: its print, the room's secret total (if seen) and the learned spots. */
	public static final class Cell {
		public final RoomPrint.Print print;
		public int total = -1;
		public final List<Secret> secrets = new ArrayList<>();

		Cell(RoomPrint.Print print) {
			this.print = print;
		}
	}

	/** A cell found in the world, with how it's turned there. */
	public record Match(Cell cell, int rotation) {
	}

	public static final int MAX_CELLS = 2000;
	public static final int MAX_SECRETS_PER_CELL = 24;

	/** Middle-column hash -> cells with that hash (several rooms can share one). */
	private final Map<Long, List<Cell>> cells = new HashMap<>();
	private int count;
	private int version;

	public int size() {
		return count;
	}

	public int version() {
		return version;
	}

	/** The known cell at (cx, cz) and its turn, or null. */
	public Match find(RoomPrint.Blocks b, int cx, int cz) {
		long center = RoomPrint.centerHash(b, cx, cz);
		if (center == 0) {
			return null;
		}
		List<Cell> list = cells.get(center);
		if (list == null) {
			return null;
		}
		for (Cell c : list) {
			int r = RoomPrint.rotation(b, cx, cz, c.print);
			if (r >= 0) {
				return new Match(c, r);
			}
		}
		return null;
	}

	/** Finds the cell, or learns it now (turn 0). Null when it can't be recognised (not loaded, plain). */
	public Match findOrLearn(RoomPrint.Blocks b, int cx, int cz) {
		Match m = find(b, cx, cz);
		if (m != null || count >= MAX_CELLS) {
			return m;
		}
		RoomPrint.Print p = RoomPrint.learn(b, cx, cz);
		if (p == null) {
			return null;
		}
		Cell c = new Cell(p);
		cells.computeIfAbsent(p.center(), k -> new ArrayList<>(1)).add(c);
		count++;
		version++;
		return new Match(c, 0);
	}

	/**
	 * Saves a secret at a world position inside cell (cx, cz) turned {@code rotation}.
	 * A spot within 1.5 blocks of a known one isn't added twice. True if it was new.
	 */
	public boolean addSecret(Match m, int cx, int cz, Kind kind, int x, int y, int z) {
		int[] local = RoomPrint.unrotate(x - RoomPrint.middle(cx), z - RoomPrint.middle(cz), m.rotation());
		for (Secret s : m.cell().secrets) {
			int ddx = s.dx() - local[0];
			int ddy = s.y() - y;
			int ddz = s.dz() - local[1];
			if (ddx * ddx + ddy * ddy + ddz * ddz <= 2) {
				return false;
			}
		}
		if (m.cell().secrets.size() >= MAX_SECRETS_PER_CELL) {
			return false;
		}
		m.cell().secrets.add(new Secret(kind, local[0], y, local[1]));
		version++;
		return true;
	}

	/** World position of a learned secret in a cell turned {@code rotation}: {x, y, z}. */
	public static int[] worldPos(Secret s, int cx, int cz, int rotation) {
		int[] o = RoomPrint.rotate(s.dx(), s.dz(), rotation);
		return new int[] {RoomPrint.middle(cx) + o[0], s.y(), RoomPrint.middle(cz) + o[1]};
	}

	public void setTotal(Match m, int total) {
		if (total >= 0 && m.cell().total != total) {
			m.cell().total = total;
			version++;
		}
	}

	public void clear() {
		cells.clear();
		count = 0;
		version++;
	}

	// ------------------------------------------------------------------ saving

	public JsonArray toJson() {
		JsonArray a = new JsonArray();
		for (List<Cell> list : cells.values()) {
			for (Cell c : list) {
				JsonObject j = new JsonObject();
				j.addProperty("center", c.print.center());
				j.addProperty("ref", c.print.ref());
				j.addProperty("refHash", c.print.refHash());
				j.addProperty("total", c.total);
				JsonArray s = new JsonArray();
				for (Secret sec : c.secrets) {
					JsonArray e = new JsonArray();
					e.add(sec.kind().name());
					e.add(sec.dx());
					e.add(sec.y());
					e.add(sec.dz());
					s.add(e);
				}
				j.add("secrets", s);
				a.add(j);
			}
		}
		return a;
	}

	public void fromJson(JsonElement el) {
		clear();
		if (el == null || !el.isJsonArray()) {
			return;
		}
		for (JsonElement e : el.getAsJsonArray()) {
			try {
				JsonObject j = e.getAsJsonObject();
				Cell c = new Cell(new RoomPrint.Print(j.get("center").getAsLong(), j.get("ref").getAsInt(),
						j.get("refHash").getAsLong()));
				c.total = j.has("total") ? j.get("total").getAsInt() : -1;
				if (j.has("secrets")) {
					for (JsonElement s : j.getAsJsonArray("secrets")) {
						JsonArray a = s.getAsJsonArray();
						if (c.secrets.size() < MAX_SECRETS_PER_CELL) {
							c.secrets.add(new Secret(Kind.valueOf(a.get(0).getAsString()), a.get(1).getAsInt(),
									a.get(2).getAsInt(), a.get(3).getAsInt()));
						}
					}
				}
				if (count < MAX_CELLS) {
					cells.computeIfAbsent(c.print.center(), k -> new ArrayList<>(1)).add(c);
					count++;
				}
			} catch (RuntimeException ignored) {
				// skip a broken cell
			}
		}
		version++;
	}
}

package dev.senlxng.skyblockmod.combat;

import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Bestiary progress per mob: the tier you're working towards and kills still needed, read
 * from the Bestiary menu and counted down as you kill. Pure Java.
 */
public final class Bestiary {
	/** Progress for one mob. */
	public static final class Progress {
		public final String name;
		public int nextTier;
		public double left;
		public long lastKill;

		Progress(String name, int nextTier, double left) {
			this.name = name;
			this.nextTier = nextTier;
			this.left = left;
		}
	}

	private final Map<String, Progress> mobs = new LinkedHashMap<>();

	/** "Zombie VII" or "Zombie 7" -> "Zombie" (the menu item shows the current tier after the name). */
	public static String mobName(String itemName) {
		String s = itemName.trim();
		int sp = s.lastIndexOf(' ');
		if (sp > 0) {
			String last = s.substring(sp + 1);
			if (last.matches("[IVXLC]+|\\d+")) {
				return s.substring(0, sp).trim();
			}
		}
		return s;
	}

	public void set(String mob, int nextTier, double left) {
		Progress p = mobs.get(mob.toLowerCase(Locale.ROOT));
		if (p == null) {
			mobs.put(mob.toLowerCase(Locale.ROOT), new Progress(mob, nextTier, left));
		} else {
			p.nextTier = nextTier;
			p.left = left;
		}
	}

	public Progress get(String mob) {
		return mobs.get(mob.toLowerCase(Locale.ROOT));
	}

	/** The tracked mob whose name is in this name tag ("[Lv1] Zombie 100❤" -> Zombie), or null. */
	public Progress match(String tag) {
		String t = tag.toLowerCase(Locale.ROOT);
		Progress best = null;
		for (Map.Entry<String, Progress> e : mobs.entrySet()) {
			if (t.contains(e.getKey()) && (best == null || e.getKey().length() > best.name.length())) {
				best = e.getValue();
			}
		}
		return best;
	}

	/** One kill of {@code p}. */
	public void kill(Progress p, long now) {
		p.left = Math.max(0, p.left - 1);
		p.lastKill = now;
	}

	public Iterable<Progress> all() {
		return mobs.values();
	}

	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		for (Progress p : mobs.values()) {
			JsonObject e = new JsonObject();
			e.addProperty("tier", p.nextTier);
			e.addProperty("left", p.left);
			o.add(p.name, e);
		}
		return o;
	}

	public void fromJson(JsonObject o) {
		mobs.clear();
		if (o != null) {
			for (String k : o.keySet()) {
				JsonObject e = o.getAsJsonObject(k);
				set(k, e.get("tier").getAsInt(), e.get("left").getAsDouble());
			}
		}
	}
}

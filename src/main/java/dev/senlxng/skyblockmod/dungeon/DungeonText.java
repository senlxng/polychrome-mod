package dev.senlxng.skyblockmod.dungeon;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dungeon chat and scoreboard text. Pure Java; text without colour codes.
 *
 * <pre>
 * Starting in 1 second.  /  [NPC] Mort: Here, I found this map...     run start
 * The BLOOD DOOR has been opened!                                     blood open
 * [BOSS] The Watcher: You have proven yourself. You may pass.         blood done
 * [BOSS] Maxor: ...   (any boss but The Watcher)                       boss
 * > EXTRA STATS <  /  Team Score: 300 (S+)                             end
 * ☠ Steve was killed by Lost Adventurer and became a ghost.            death
 * [M] Steve 1,234❤   /   [H] Alex DEAD                                 teammate (scoreboard)
 * </pre>
 */
public final class DungeonText {
	public enum Split { START, BLOOD_OPEN, BLOOD_DONE, BOSS, END }

	private static final Pattern BOSS = Pattern.compile("^\\[BOSS\\] (.+?):");
	private static final Pattern DEATH = Pattern.compile("^☠ (\\w{1,16}) (?:was|were) killed");
	private static final Pattern DEATH2 = Pattern.compile("^☠ (\\w{1,16}) (?:died|disconnected)");
	private static final Pattern MATE = Pattern.compile("^\\[([A-Z])\\] ([A-Za-z0-9_]{1,16})\\b.*?(DEAD|([\\d,.]+[kM]?)❤)");
	private static final Pattern FLOOR = Pattern.compile("\\(([EFM]\\d)\\)");

	private DungeonText() {
	}

	/** Which split this chat line marks, or null. */
	public static Split split(String line) {
		String l = line.trim();
		if (l.equals("Starting in 1 second.") || l.startsWith("[NPC] Mort: Here, I found this map")) {
			return Split.START;
		}
		if (l.equals("The BLOOD DOOR has been opened!")) {
			return Split.BLOOD_OPEN;
		}
		if (l.startsWith("[BOSS] The Watcher: You have proven yourself")) {
			return Split.BLOOD_DONE;
		}
		if (l.contains("> EXTRA STATS <") || l.startsWith("Team Score:")) {
			return Split.END;
		}
		Matcher b = BOSS.matcher(l);
		if (b.find() && !b.group(1).equals("The Watcher")) {
			return Split.BOSS;
		}
		return null;
	}

	/** Who died in a "☠ ..." line ("You" for you), or null. */
	public static String death(String line) {
		String l = line.trim();
		Matcher m = DEATH.matcher(l);
		if (m.find()) {
			return m.group(1);
		}
		m = DEATH2.matcher(l);
		return m.find() ? m.group(1) : null;
	}

	/** A teammate on the dungeon scoreboard: class letter, name, health (-1 when DEAD). */
	public record Mate(char cls, String name, double health) {
		public boolean dead() {
			return health < 0;
		}
	}

	public static Mate mate(String sidebarLine) {
		Matcher m = MATE.matcher(sidebarLine.trim());
		if (!m.find()) {
			return null;
		}
		double hp = m.group(3).equals("DEAD") ? -1 : dev.senlxng.skyblockmod.skyblock.TextUtil.parseCompact(m.group(4));
		return Double.isNaN(hp) ? null : new Mate(m.group(1).charAt(0), m.group(2), hp);
	}

	/** "F7" / "M3" from "The Catacombs (F7)", else "". */
	public static String floor(String zone) {
		Matcher m = FLOOR.matcher(zone);
		return m.find() ? m.group(1) : "";
	}

	// ---- Three Weirdos: the one telling the truth (a known line) has the reward ----

	private static final String[] TRUE_LINES = {
			"The reward is not in my chest!",
			"At least one of them is lying, and the reward is not in",
			"My chest doesn't have the reward. We are all telling the truth.",
			"My chest has the reward and I'm telling the truth!",
			"The reward isn't in any of our chests.",
			"Both of them are telling the truth. Also,"};
	private static final Pattern NPC = Pattern.compile("^\\[NPC\\] (\\w+): (.+)$");

	/** The weirdo whose chest has the reward, if this line is his true statement; else null. */
	public static String weirdo(String line) {
		Matcher m = NPC.matcher(line.trim());
		if (!m.matches()) {
			return null;
		}
		for (String t : TRUE_LINES) {
			if (m.group(2).startsWith(t)) {
				return m.group(1);
			}
		}
		return null;
	}

	// ---- Croesus / reward chest contents ----

	/** Item lines between "Contents" and the next empty line ("Wither Essence x20" stays as is). */
	public static List<String> contents(List<String> lore) {
		List<String> out = new java.util.ArrayList<>();
		boolean in = false;
		for (String raw : lore) {
			String l = raw.trim();
			if (l.equalsIgnoreCase("Contents")) {
				in = true;
			} else if (in && l.isEmpty()) {
				break;
			} else if (in) {
				out.add(l);
			}
		}
		return out;
	}

	/** "Wither Essence x20" -> {"Wither Essence", "20"}; "Recombobulator 3000" -> {name, "1"}. */
	public static String[] nameCount(String line) {
		Matcher m = Pattern.compile("^(.+?) x([\\d,]+)$").matcher(line);
		return m.matches() ? new String[] {m.group(1), m.group(2).replace(",", "")} : new String[] {line, "1"};
	}

	/** Blaze puzzle: health in a blaze tag ("[Lv15] Blaze 1,234/2,000❤"), NaN if not a blaze. */
	public static double blazeHealth(String tag) {
		if (!tag.toLowerCase(Locale.ROOT).contains("blaze")) {
			return Double.NaN;
		}
		Matcher m = Pattern.compile("([\\d,.]+[kM]?)(?:/[\\d,.]+[kM]?)?❤").matcher(tag);
		return m.find() ? dev.senlxng.skyblockmod.skyblock.TextUtil.parseCompact(m.group(1)) : Double.NaN;
	}
}

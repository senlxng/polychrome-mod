package dev.senlxng.skyblockmod.qol;

import java.util.ArrayList;
import java.util.List;

/**
 * Groups Hypixel's tab list into sections for the custom tab list, pure Java. A line that
 * isn't indented starts a section ("Skills:", "Area: Hub"); indented lines belong to it.
 * Empty lines are dropped. Player names (not indented, right after "Players (n)" until the
 * next empty line) stay in the players section, cut to its title unless asked for.
 */
public final class TabLayout {
	/** A section: title (raw, with § codes) and its lines (raw). */
	public record Section(String title, List<String> lines) {
	}

	private TabLayout() {
	}

	/**
	 * @param raw      lines with § codes
	 * @param clean    the same lines without codes
	 * @param indented whether each line is indented
	 * @param players  keep the player names under "Players (n)"
	 * @param maxLines cut each section to this many lines
	 */
	public static List<Section> sections(String[] raw, String[] clean, boolean[] indented, int count,
			boolean players, int maxLines) {
		List<Section> out = new ArrayList<>();
		Section cur = null;
		boolean inPlayers = false;
		for (int i = 0; i < count; i++) {
			String c = clean[i] == null ? "" : clean[i].trim();
			if (c.isEmpty()) {
				inPlayers = false; // the players column ends with empty filler lines
				continue;
			}
			if (inPlayers && !indented[i] && !c.contains(":")) {
				// A player name (not indented on Hypixel)
				if (players && cur.lines().size() < maxLines) {
					cur.lines().add(raw[i].trim());
				}
				continue;
			}
			if (!indented[i]) {
				inPlayers = c.startsWith("Players (");
				cur = new Section(raw[i].trim(), new ArrayList<>());
				out.add(cur);
				continue;
			}
			if (cur == null) {
				cur = new Section("", new ArrayList<>());
				out.add(cur);
			}
			if (inPlayers && !players) {
				continue;
			}
			if (cur.lines().size() < maxLines) {
				cur.lines().add(raw[i].trim());
			}
		}
		return out;
	}
}

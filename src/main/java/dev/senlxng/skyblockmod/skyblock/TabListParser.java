package dev.senlxng.skyblockmod.skyblock;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the SkyBlock tab list widgets. Pure Java: give it every tab entry's text.
 * Only "Key: value" lines we know are used; everything else is ignored.
 *
 * <pre>
 * Area: Hub              (or "Dungeon: Catacombs" inside a dungeon)
 * Server: mini45CD
 * Profile: Apple ♲
 * SB Level: [234] 12/100 XP
 * Skills: Farming 55: 45.2%     (or one skill per line: " Mining XL: MAX")
 * </pre>
 */
public final class TabListParser {
	private static final Pattern SKILL = Pattern.compile(
			"(Farming|Mining|Combat|Foraging|Fishing|Enchanting|Alchemy|Carpentry|Taming|Hunting"
					+ "|Runecrafting|Social) (\\d+|[IVXLC]+): (MAX|[\\d.,]+%)");

	private TabListParser() {
	}

	/** Fills the tab fields of {@code out} (resets them first). */
	public static void parse(String[] rawLines, int count, ContextData out) {
		out.resetTab();
		for (int i = 0; i < count; i++) {
			String line = TextUtil.clean(rawLines[i]);
			if (line.length() < 5) {
				continue;
			}
			if (line.endsWith("%") || line.endsWith("MAX")) {
				// maybe a skill line like "Skills: Farming 55: 45.2%" or "Mining XL: MAX"
				readSkill(line, out);
			}
			if (line.startsWith("Area: ")) {
				setIsland(out, line.substring(6), false);
			} else if (line.startsWith("Dungeon: ")) {
				setIsland(out, line.substring(9), true);
			} else if (line.startsWith("Server: ")) {
				out.serverFromTab = firstWord(line, 8);
			} else if (line.startsWith("Profile: ")) {
				out.profile = firstWord(line, 9);
			} else if (line.startsWith("Secrets Found: ") && !line.endsWith("%")) {
				out.dungeonSecrets = intAfter(line, 15);
			} else if (line.startsWith("Crypts: ")) {
				out.dungeonCrypts = intAfter(line, 8);
			} else if (line.startsWith("Completed Rooms: ")) {
				out.dungeonRooms = intAfter(line, 17);
			} else if (line.startsWith("SB Level: ")) {
				int open = line.indexOf('[');
				if (open >= 0) {
					double level = TextUtil.parseNumber(line, open + 1);
					out.sbLevel = Double.isNaN(level) ? -1 : (int) level;
				}
			}
		}
	}

	private static int intAfter(String line, int from) {
		double v = TextUtil.parseNumber(line, from);
		return Double.isNaN(v) ? -1 : (int) v;
	}

	private static void readSkill(String line, ContextData out) {
		Matcher m = SKILL.matcher(line);
		if (!m.find()) {
			return;
		}
		Skill skill = Skill.fromName(m.group(1));
		int level = TextUtil.parseLevel(m.group(2));
		if (skill == null || level < 0) {
			return;
		}
		int i = skill.ordinal();
		out.skillLevel[i] = level;
		boolean maxed = m.group(3).equals("MAX");
		out.skillMaxed[i] = maxed;
		out.skillPercent[i] = maxed ? 100 : TextUtil.parseNumber(m.group(3), 0);
	}

	private static void setIsland(ContextData out, String name, boolean dungeon) {
		String n = name.trim();
		out.islandName = n;
		out.dungeon = dungeon;
		out.island = dungeon ? Island.DUNGEON : Island.fromName(n);
	}

	private static String firstWord(String line, int from) {
		int end = line.indexOf(' ', from);
		return (end < 0 ? line.substring(from) : line.substring(from, end)).trim();
	}
}

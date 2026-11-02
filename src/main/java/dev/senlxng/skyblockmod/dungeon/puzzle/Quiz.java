package dev.senlxng.skyblockmod.dungeon.puzzle;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Quiz puzzle (Oruo the Omniscient): a question in chat, then three options
 * ("ⓐ Rick", "ⓑ Pat", "ⓒ Marco"). This holds a built-in list of answers and says which
 * option is right. Pure Java; text without colour codes.
 *
 * <p>Written from memory, not checked on live Hypixel: questions or answers may be worded
 * differently there. A question we don't know gives no answer (never a guess).
 */
public final class Quiz {
	private static final String YEAR_QUESTION = "what skyblock year is it?";

	/** Question (lower case) -> every accepted answer. */
	static final Map<String, List<String>> ANSWERS = Map.ofEntries(
			Map.entry("what is the status of the watcher?", List.of("Stalker")),
			Map.entry("what is the status of bonzo?", List.of("New Necromancer")),
			Map.entry("what is the status of scarf?", List.of("Apprentice Necromancer")),
			Map.entry("what is the status of the professor?", List.of("Professor")),
			Map.entry("what is the status of thorn?", List.of("Shaman Necromancer")),
			Map.entry("what is the status of livid?", List.of("Master Necromancer")),
			Map.entry("what is the status of sadan?", List.of("Necromancer Lord")),
			Map.entry("what is the status of maxor?", List.of("Young Wither")),
			Map.entry("what is the status of goldor?", List.of("Wither Soldier")),
			Map.entry("what is the status of storm?", List.of("Elementalist")),
			Map.entry("what is the status of necron?", List.of("Wither Lord")),
			Map.entry("what is the status of maxor, storm, goldor, and necron?", List.of("Wither Lords")),
			Map.entry("which brother is on the spider's den?", List.of("Rick")),
			Map.entry("what is the name of rick's brother?", List.of("Pat")),
			Map.entry("what is the name of the painter in the hub?", List.of("Marco")),
			Map.entry("what is the name of the person that upgrades pets?", List.of("Kat")),
			Map.entry("what is the name of the lady of the nether?", List.of("Elle")),
			Map.entry("which villager in the village gives you a rogue sword?", List.of("Jamie")),
			Map.entry("what is the name of the vendor in the hub who sells stained glass?", List.of("Wool Weaver")),
			Map.entry("which type of gemstone has the lowest breaking power?", List.of("Ruby")),
			Map.entry("which of these enemies does not spawn in the spider's den?", List.of(
					"Zombie Spider", "Cave Spider", "Wither Skeleton", "Dashing Spooder", "Broodfather", "Night Spider")),
			Map.entry("which of these monsters only spawns at night?", List.of("Zombie Villager", "Ghast")),
			Map.entry("which of these is not a dragon in the end?", List.of("Zoomer Dragon", "Weak Dragon",
					"Stonk Dragon", "Holy Dragon", "Boomer Dragon", "Booger Dragon", "Older Dragon", "Elder Dragon",
					"Stable Dragon", "Professor Dragon")));

	private static final String MARKS = "ⓐⓑⓒ";

	private Quiz() {
	}

	/** True if this line is a question we know (centred text, so trimmed first). */
	public static boolean isQuestion(String line) {
		String q = line.trim().toLowerCase(Locale.ROOT);
		return q.equals(YEAR_QUESTION) || ANSWERS.containsKey(q);
	}

	/** Option index 0..2 for "ⓐ ...", "ⓑ ...", "ⓒ ...", else -1. */
	public static int optionIndex(String line) {
		String l = line.trim();
		return l.isEmpty() ? -1 : MARKS.indexOf(l.charAt(0));
	}

	/** The option's text without the letter ("ⓑ Pat" -> "Pat"). */
	public static String optionText(String line) {
		return line.trim().substring(1).trim();
	}

	/**
	 * Is {@code option} (text without the letter) a right answer to {@code question}?
	 * {@code skyblockYear} is today's SkyBlock year, for "What SkyBlock year is it?".
	 */
	public static boolean isRight(String question, String option, int skyblockYear) {
		String q = question.trim().toLowerCase(Locale.ROOT);
		String o = option.trim();
		if (q.equals(YEAR_QUESTION)) {
			return o.equalsIgnoreCase("Year " + skyblockYear);
		}
		List<String> ok = ANSWERS.get(q);
		if (ok == null) {
			return false;
		}
		for (String a : ok) {
			if (a.equalsIgnoreCase(o)) {
				return true;
			}
		}
		return false;
	}
}

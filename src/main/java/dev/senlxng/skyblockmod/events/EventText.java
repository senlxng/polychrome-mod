package dev.senlxng.skyblockmod.events;

import dev.senlxng.skyblockmod.alchemy.EffectText;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rift, Kuudra and Hoppity text, pure Java; pass text without colour codes. Written from
 * memory (unverified live):
 * <pre>
 * Rift sidebar:  "ф Left: 12m 34s" / "Time Left: 12m 34s" / "ф 12m 34s left"
 * Kuudra chat:   "[NPC] Elle: Okay adventurers, I will go and fish up Kuudra!"   (supplies phase)
 *                "Steve recovered one of Elle's supplies! (3/6)"
 *                "[NPC] Elle: OMG! Great work collecting my supplies!"           (build phase)
 *                "[NPC] Elle: Phew! The Ballista is finally ready! ..."          (fight phase)
 *                "[NPC] Elle: POW! SURELY THAT'S IT! ..."                         (kill phase)
 *                "KUUDRA DOWN!"  /  "DEFEAT"                                       (end)
 * Hoppity chat:  "HOPPITY'S HUNT A Chocolate Lunch Egg has appeared!"
 *                "HOPPITY'S HUNT You found a Chocolate Lunch Egg near the fountain!"
 * </pre>
 */
public final class EventText {
	public enum Kuudra { SUPPLIES, BUILD, FIGHT, KILL, DONE, FAILED }

	private static final Pattern SUPPLY = Pattern.compile("recovered one of Elle's supplies! \\((\\d+)/(\\d+)\\)");
	private static final Pattern EGG = Pattern.compile("HOPPITY'S HUNT (?:A|You found a) Chocolate (\\w+) Egg");
	private static final Pattern TIER = Pattern.compile("Kuudra's Hollow \\((T\\d)\\)");

	private EventText() {
	}

	/** Seconds left in the Rift from a sidebar line, NaN if the line isn't the timer. */
	public static double riftLeft(String line) {
		String l = line.trim();
		boolean marked = l.indexOf('ф') >= 0 || l.contains("Left") || l.contains("left");
		if (!marked) {
			return Double.NaN;
		}
		String t = l.replace("ф", "").replace("Time Left:", "").replace("Left:", "").replace("left", "").trim();
		return EffectText.duration(t);
	}

	/** The phase a Kuudra chat line starts, or null. */
	public static Kuudra kuudra(String chat) {
		String s = chat.trim();
		if (s.startsWith("[NPC] Elle: Okay adventurers, I will go and fish up Kuudra")) {
			return Kuudra.SUPPLIES;
		}
		if (s.startsWith("[NPC] Elle: OMG! Great work collecting my supplies")) {
			return Kuudra.BUILD;
		}
		if (s.startsWith("[NPC] Elle: Phew! The Ballista is finally ready")) {
			return Kuudra.FIGHT;
		}
		if (s.startsWith("[NPC] Elle: POW! SURELY THAT'S IT")) {
			return Kuudra.KILL;
		}
		if (s.startsWith("KUUDRA DOWN!")) {
			return Kuudra.DONE;
		}
		if (s.equals("DEFEAT")) {
			return Kuudra.FAILED;
		}
		return null;
	}

	/** "(3/6)" from a supply line: {3, 6}, or null. */
	public static int[] supplies(String chat) {
		Matcher m = SUPPLY.matcher(chat);
		return m.find() ? new int[] {Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))} : null;
	}

	/** "T5" from the Kuudra sidebar/area line, or null. */
	public static String kuudraTier(String line) {
		Matcher m = TIER.matcher(line);
		return m.find() ? m.group(1) : null;
	}

	/** Hoppity egg line: {"Lunch", "appeared"} or {"Lunch", "found"}; null if not one. */
	public static String[] egg(String chat) {
		Matcher m = EGG.matcher(chat.trim());
		if (!m.find()) {
			return null;
		}
		return new String[] {m.group(1), chat.contains("You found") ? "found" : "appeared"};
	}
}

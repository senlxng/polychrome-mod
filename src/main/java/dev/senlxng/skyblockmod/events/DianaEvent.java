package dev.senlxng.skyblockmod.events;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Diana's Mythological Ritual: reads its chat lines and knows if the event is on right now.
 * Pure Java. Only lines that are exactly Hypixel's own count: a player writing the same words
 * has their name in front, which doesn't match.
 */
public final class DianaEvent {
	/** Digging a burrow proves the event is on for this long (e.g. Jerry's Perkpocalypse). */
	static final long PROOF_MS = 15 * 60_000;
	private static final String PERK = "Mythological Ritual";
	private static final Pattern DUG = Pattern.compile(
			"^You (?:dug out a Griffin Burrow|finished the Griffin [Bb]urrow chain)! \\((\\d{1,2})/(\\d{1,2})\\)$");
	private static final Pattern NOT_ACTIVE = Pattern.compile("^The [Mm]ythological [Rr]itual isn't active!$");

	private long provenAt;
	private boolean saidOff;
	private int chain;
	private int chainLength;

	public enum Line {
		NONE, BURROW_DUG, EVENT_OFF
	}

	/** Reads one cleaned chat line. Reading the same line twice changes nothing more. */
	public Line onChat(String line, long now) {
		if (line == null || line.length() > 80) {
			return Line.NONE;
		}
		Matcher m = DUG.matcher(line);
		if (m.matches()) {
			provenAt = now;
			saidOff = false;
			chain = Integer.parseInt(m.group(1));
			chainLength = Integer.parseInt(m.group(2));
			return Line.BURROW_DUG;
		}
		if (NOT_ACTIVE.matcher(line).matches()) {
			provenAt = 0;
			saidOff = true;
			chain = 0;
			chainLength = 0;
			return Line.EVENT_OFF;
		}
		return Line.NONE;
	}

	/**
	 * Whether the event is on: a burrow was dug lately, or the mayor or minister has the perk.
	 * Not after Hypixel said it isn't active, and not when we don't know.
	 */
	public boolean active(Election election, long now) {
		if (provenAt != 0 && now - provenAt < PROOF_MS) {
			return true;
		}
		return !saidOff && hasPerk(election);
	}

	static boolean hasPerk(Election e) {
		if (e == null) {
			return false;
		}
		for (Election.Perk p : e.perks) {
			if (PERK.equalsIgnoreCase(p.name())) {
				return true;
			}
		}
		return e.ministerPerk != null && PERK.equalsIgnoreCase(e.ministerPerk.name());
	}

	/** "2" of "(2/4)": burrows dug in the current chain, 0 if not known. */
	public int chain() {
		return chain;
	}

	public int chainLength() {
		return chainLength;
	}

	/** New lobby: burrow chains don't come along. What we know about the event stays. */
	public void newLobby() {
		chain = 0;
		chainLength = 0;
		saidOff = false;
	}

	public void reset() {
		newLobby();
		provenAt = 0;
	}
}

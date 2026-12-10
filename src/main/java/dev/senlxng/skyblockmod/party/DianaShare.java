package dev.senlxng.skyblockmod.party;

import dev.senlxng.skyblockmod.combat.CombatText;
import dev.senlxng.skyblockmod.waypoint.SharedCoords;

/**
 * Decides whether one of your own rare Diana finds is sent to party chat on its own (an
 * opt-in setting, OFF by default). Pure Java: it never sends anything itself. Nothing is
 * queued: a find that can't be sent right now is simply not sent.
 */
public final class DianaShare {
	/** At least this long between two automatic messages of the same kind. */
	static final long GAP_MS = 10_000;
	/** At most {@link #BURST} automatic messages in this time. */
	static final long WINDOW_MS = 5 * 60_000;
	static final int BURST = 5;

	public enum Find {
		MOB, DROP
	}

	public enum Decision {
		SEND,
		/** The setting is off (the default). */
		OFF,
		/** Not one of the finds picked in the settings. */
		NOT_PICKED,
		NOT_IN_HUB, EVENT_OFF, NOT_IN_PARTY,
		/** Too soon after the last automatic message, or too many lately. */
		TOO_SOON
	}

	/** Rare drops worth telling the party about (the drop text must start with one of these). */
	private static final String[] DROPS = {"Chimera", "Daedalus Stick", "Minos Relic", "Manti-core",
			"Fateful Stinger", "Crown of Greed", "Shimmering Wool", "Brain Food", "Braided Griffin Feather",
			"Mythological Dye"};

	/** The same line again this soon is the same find, not a second mob. */
	static final long SAME_FIND_MS = 3_000;

	private String lastMob;
	private long lastMobAt;
	private final long[] sentAt = new long[BURST];
	private final long[] lastOf = new long[Find.values().length];
	private int next;

	public Decision decide(Find kind, boolean on, boolean picked, boolean inHub, boolean eventOn, boolean inParty, long now) {
		if (!on) {
			return Decision.OFF;
		}
		if (!picked) {
			return Decision.NOT_PICKED;
		}
		if (!inHub) {
			return Decision.NOT_IN_HUB;
		}
		if (!eventOn) {
			return Decision.EVENT_OFF;
		}
		if (!inParty) {
			return Decision.NOT_IN_PARTY;
		}
		long last = lastOf[kind.ordinal()];
		long oldest = sentAt[next]; // the BURST-th message before this one
		if (last != 0 && now - last < GAP_MS || oldest != 0 && now - oldest < WINDOW_MS) {
			return Decision.TOO_SOON;
		}
		return Decision.SEND;
	}

	/**
	 * Call once for every dig line. False if it's the same find as just before (Hypixel repeated
	 * the line): then neither share nor offer it again.
	 */
	public boolean newFind(String mob, long now) {
		boolean repeat = mob.equals(lastMob) && now - lastMobAt < SAME_FIND_MS;
		lastMob = mob;
		lastMobAt = now;
		return !repeat;
	}

	/** Call when a message was really sent. */
	public void sent(Find kind, long now) {
		lastOf[kind.ordinal()] = now;
		sentAt[next] = now;
		next = (next + 1) % BURST;
	}

	public void reset() {
		java.util.Arrays.fill(sentAt, 0);
		java.util.Arrays.fill(lastOf, 0);
		next = 0;
		lastMob = null;
	}

	/** You and at least one other person (an invite nobody accepted yet isn't a party). */
	public static boolean inParty(Party party, String me) {
		if (party == null || !party.inParty()) {
			return false;
		}
		for (Party.Member m : party.members()) {
			if (!m.name().equalsIgnoreCase(me)) {
				return true;
			}
		}
		return false;
	}

	/** "pc x: 1, y: 70, z: 2 Minos Inquisitor" (no slash); the same text as the one-press share. */
	public static String mobCommand(int x, int y, int z, String mob) {
		return "pc " + SharedCoords.format(x, y, z, mob);
	}

	/** "pc RARE DROP! Chimera I" (no slash): no coordinates, a drop isn't a place to go to. */
	public static String dropCommand(String drop) {
		return "pc RARE DROP! " + drop;
	}

	/**
	 * Your own rare Diana drop in this cleaned chat line ("RARE DROP! Chimera I (+250% ...)" ->
	 * "Chimera I"), or null. Chat from players starts with a name or channel, so it never counts.
	 */
	public static String rareDrop(String line) {
		CombatText.Drop d = line == null ? null : CombatText.drop(line);
		if (d == null) {
			return null;
		}
		String item = d.item();
		if (item.startsWith("You dug out ")) {
			item = item.substring(12).replaceFirst("^an? ", "").replaceFirst("!$", "");
		}
		return isRareDrop(item) ? item : null;
	}

	/** Whether an item name is one of the rare Diana drops. */
	static boolean isRareDrop(String item) {
		if (item != null) {
			for (String d : DROPS) {
				if (item.regionMatches(true, 0, d, 0, d.length())
						&& (item.length() == d.length() || !Character.isLetterOrDigit(item.charAt(d.length())))) {
					return true;
				}
			}
		}
		return false;
	}
}

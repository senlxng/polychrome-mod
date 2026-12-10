package dev.senlxng.skyblockmod.profile;

import dev.senlxng.skyblockmod.party.PartyActions;

/**
 * The Player Interactions list (0.5.23-alpha): the exact command each button sends for a
 * player. Pure. One click = one command; never sent by itself. VIEW, COMPARE and COPY send nothing.
 */
public final class PlayerActions {
	public enum Action {
		VIEW("View Profile", null),
		COMPARE("Compare with me", null),
		INVITE("Party invite", "p invite %s"),
		KICK("Party kick", "p kick %s"),
		TRADE("Trade", "trade %s"),
		VISIT("Visit", "visit %s"),
		FRIEND("Friend add", "f add %s"),
		COPY("Copy name", null);

		public final String label;
		private final String format;

		Action(String label, String format) {
			this.label = label;
			this.format = format;
		}
	}

	private PlayerActions() {
	}

	/** The command without "/", or null if the action sends nothing or the name isn't a valid name. */
	public static String command(Action a, String name) {
		if (a.format == null || name == null || !PartyActions.validName(name.trim())) {
			return null;
		}
		return String.format(a.format, name.trim());
	}
}

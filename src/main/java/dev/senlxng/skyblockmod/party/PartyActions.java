package dev.senlxng.skyblockmod.party;

import java.util.regex.Pattern;

/**
 * The Hypixel commands the Party Menu buttons send, one command per click. Pure Java so the
 * exact text is unit-tested. Names are checked against Minecraft's name rules first, so text
 * typed into the invite box can never turn into a different command.
 */
public final class PartyActions {
	private PartyActions() {
	}

	/** What a button does. {@code needsName} = it acts on one player. */
	public enum Action {
		LIST("pl", false, false),
		WARP("p warp", false, true),
		INVITE("p invite", true, false),
		PROMOTE("p promote", true, true),
		TRANSFER("p transfer", true, true),
		KICK("p kick", true, true),
		LEAVE("p leave", false, false),
		DISBAND("p disband", false, true);

		/** The command without the leading slash. */
		public final String command;
		public final boolean needsName;
		/** Only the party leader may do this on Hypixel. */
		public final boolean leaderOnly;

		Action(String command, boolean needsName, boolean leaderOnly) {
			this.command = command;
			this.needsName = needsName;
			this.leaderOnly = leaderOnly;
		}

		/** Hard to undo: the menu asks for a second click. */
		public boolean risky() {
			return this == TRANSFER || this == KICK || this == LEAVE || this == DISBAND;
		}
	}

	private static final Pattern NAME = Pattern.compile("\\w{1,16}");

	public static boolean validName(String name) {
		return name != null && NAME.matcher(name).matches();
	}

	/**
	 * The command to send (no slash), or null if the action needs a name and {@code name}
	 * isn't a valid Minecraft name.
	 */
	public static String command(Action a, String name) {
		if (!a.needsName) {
			return a.command;
		}
		String n = name == null ? "" : name.trim();
		return validName(n) ? a.command + " " + n : null;
	}
}

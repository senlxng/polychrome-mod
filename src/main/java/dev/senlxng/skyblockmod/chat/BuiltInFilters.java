package dev.senlxng.skyblockmod.chat;

import java.util.regex.Pattern;

/** Ready-made chat filters you can switch on in the Chat module. Pure Java. */
public final class BuiltInFilters {
	public enum Filter {
		/** "Since you've been away you earned 0 coins as interest in your personal bank account!" */
		ZERO_INTEREST("\\b0 coins as interest\\b"),
		/** "[MVP+] Someone joined the lobby!", ">>> [MVP++] Someone joined the lobby! <<<" */
		LOBBY_JOINS("joined the lobby!\\s*(<<<)?$"),
		/** "Your Implosion hit 3 enemies for 1,234.5 damage." */
		ABILITY_DAMAGE("^Your .+ hit [\\d,]+ enem(y|ies) for [\\d,.]+ damage\\.$"),
		/** "There are blocks in the way!" */
		BLOCKS_IN_WAY("^There are blocks in the way!$"),
		/** "Profile ID: 1234-..." and "You are playing on profile: Apple" */
		PROFILE_INFO("^(Profile ID: |You are playing on profile: )"),
		/** "Your Kill Combo has expired! You reached a 15 Kill Combo!" and "+5 Kill Combo +3% ✯ Magic Find" */
		KILL_COMBO("(Kill Combo has expired|^\\+\\d+ Kill Combo)");

		public final Pattern pattern;

		Filter(String regex) {
			this.pattern = Pattern.compile(regex);
		}
	}

	private BuiltInFilters() {
	}

	/** The first enabled filter that matches the cleaned line, or null. */
	public static Filter match(String line, boolean[] enabled) {
		for (Filter f : Filter.values()) {
			if (enabled[f.ordinal()] && f.pattern.matcher(line).find()) {
				return f;
			}
		}
		return null;
	}
}

package dev.senlxng.skyblockmod.chat;

import java.util.Locale;

/**
 * Own Message Highlight (0.1.2-alpha): is this chat line one you sent yourself? Pure Java.
 * Looks only at the sender part (before the first ": "), so a message that mentions your
 * name is not counted. Works for "[MVP+] Name: hi", "Party > [VIP] Name: hi",
 * "Guild > Name [Officer]: hi", "Co-op > Name: hi" and "[123] [MVP+] Name: hi".
 */
public final class OwnMessage {
	private OwnMessage() {
	}

	/** @param plain the line without colour codes; @param me your username */
	public static boolean isMine(String plain, String me) {
		if (plain == null || me == null || me.isEmpty()) {
			return false;
		}
		int colon = plain.indexOf(": ");
		if (colon <= 0 || colon > 80) {
			return false;
		}
		String sender = plain.substring(0, colon);
		String low = sender.toLowerCase(Locale.ROOT);
		// Private messages: "To Name:" is yours but the line is the other person's name
		if (low.startsWith("from ") || low.startsWith("to ")) {
			return false;
		}
		for (String word : sender.split("\\s+")) {
			if (word.startsWith("[") || word.equals(">")) {
				continue;
			}
			String w = word.replaceAll("[^A-Za-z0-9_]", "");
			if (w.equalsIgnoreCase(me)) {
				return true;
			}
		}
		return false;
	}
}

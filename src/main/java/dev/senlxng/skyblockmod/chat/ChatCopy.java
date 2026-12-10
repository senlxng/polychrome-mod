package dev.senlxng.skyblockmod.chat;

/**
 * Chat Copy's text rules (0.5.18): what a message's copy button copies (the text as shown, colour
 * codes removed) and which messages get no button (empty lines and divider lines like "-----").
 * Pure Java.
 */
public final class ChatCopy {
	private ChatCopy() {
	}

	/** The text to copy: legacy § colour codes removed, spaces at the end trimmed. */
	public static String copyText(String shown) {
		if (shown == null) {
			return "";
		}
		StringBuilder b = new StringBuilder(shown.length());
		for (int i = 0; i < shown.length(); i++) {
			char c = shown.charAt(i);
			if (c == '§' && i + 1 < shown.length()) {
				i++; // skip the code letter too
				continue;
			}
			b.append(c);
		}
		int end = b.length();
		while (end > 0 && Character.isWhitespace(b.charAt(end - 1))) {
			end--;
		}
		return b.substring(0, end);
	}

	/** True when a message is worth a copy button: has a letter or digit (not blank, not a divider). */
	public static boolean worthCopying(String text) {
		for (int i = 0; i < text.length(); i++) {
			if (Character.isLetterOrDigit(text.charAt(i))) {
				return true;
			}
		}
		return false;
	}
}

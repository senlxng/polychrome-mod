package dev.senlxng.skyblockmod.party;

import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads Hypixel's party chat lines into a {@link Party}. Pure Java, never throws.
 *
 * <p>Input is the message with "§" colour codes kept (the {@code /pl} list marks online people
 * with a green ● and offline ones with a red ●). A message may hold several lines (Hypixel
 * wraps party notices in "-----" lines inside one message); each line is read on its own.
 *
 * <p><b>Note:</b> the wording is written from known Hypixel formats, not captured live yet.
 * Lines we don't know are ignored; nothing is guessed.
 */
public final class PartyChat {
	private PartyChat() {
	}

	/** An optional rank like "[MVP+] " then a Minecraft name. Group 1 = the name. */
	private static final String NAME = "(?:\\[[^\\]]+\\] )?(\\w{1,16})";

	private static final Pattern LIST_START = Pattern.compile("^Party Members \\(\\d+\\)$");
	private static final Pattern LIST_LINE = Pattern.compile("^Party (Leader|Moderators|Members): (.*)$");
	private static final Pattern JOINED_THEIRS = Pattern.compile("^You have joined " + NAME + "'s? party!$");
	private static final Pattern PARTYING_WITH = Pattern.compile("^You'll be partying with: (.+)$");
	private static final Pattern JOINED = Pattern.compile("^" + NAME + " joined the party\\.$");
	private static final Pattern PF_JOINED = Pattern.compile("^Party Finder > " + NAME + " joined the (?:dungeon )?group!.*$");
	private static final Pattern LEFT = Pattern.compile("^" + NAME + " has left the party\\.$");
	private static final Pattern REMOVED = Pattern.compile("^" + NAME + " has been removed from the party\\.$");
	private static final Pattern KICKED_OFFLINE = Pattern.compile("^Kicked (.+) because they were offline\\.$");
	private static final Pattern TRANSFERRED = Pattern.compile(
			"^The party was transferred to " + NAME + " (by|because) " + NAME + "(?: left)?\\.?$");
	private static final Pattern PROMOTED = Pattern.compile(
			"^" + NAME + " has promoted " + NAME + " to Party (Leader|Moderator)\\.?$");
	private static final Pattern DEMOTED = Pattern.compile("^" + NAME + " has demoted " + NAME + " to Party Member\\.?$");
	private static final Pattern DISCONNECTED = Pattern.compile(
			"^(?:The party leader,? )?" + NAME + " has disconnected, they have \\d+ minutes? to rejoin.*$");
	private static final Pattern REJOINED = Pattern.compile("^(?:The party leader,? )?" + NAME + " has rejoined\\.?$");
	private static final Pattern PARTY_CHAT = Pattern.compile("^(?:Party|P) > " + NAME + ": .*$");
	private static final Pattern INVITED = Pattern.compile(
			"^" + NAME + " invited " + NAME + " to the party! They have \\d+ seconds to accept\\.$");
	private static final Pattern DISBANDED = Pattern.compile("^" + NAME + " has disbanded the party!$");
	private static final Pattern A_NAME = Pattern.compile(NAME);

	/**
	 * Reads one chat message.
	 *
	 * @param legacy the message with "§" codes (may contain line breaks)
	 * @param me     your own name (for "You ..." lines)
	 * @return true if the party changed
	 */
	public static boolean apply(Party party, String legacy, String me) {
		if (legacy == null || legacy.isEmpty()) {
			return false;
		}
		// Quick exit for the many chat lines that can't be about the party
		if (legacy.indexOf("arty") < 0 && legacy.indexOf("Kicked") < 0 && legacy.indexOf("rejoined") < 0) {
			return false;
		}
		int before = party.version();
		try {
			int start = 0;
			while (start <= legacy.length()) {
				int end = legacy.indexOf('\n', start);
				if (end < 0) {
					end = legacy.length();
				}
				line(party, legacy.substring(start, end), me);
				start = end + 1;
			}
		} catch (RuntimeException e) {
			return party.version() != before; // never crash the chat
		}
		return party.version() != before;
	}

	private static void line(Party party, String legacyLine, String me) {
		String s = TextUtil.clean(legacyLine);
		if (s.isEmpty() || s.startsWith("---") || s.startsWith("▬")) {
			return;
		}
		Matcher m;
		if (LIST_START.matcher(s).matches()) {
			party.startList();
			return;
		}
		if ((m = LIST_LINE.matcher(s)).matches()) {
			Party.Role role = switch (m.group(1)) {
				case "Leader" -> Party.Role.LEADER;
				case "Moderators" -> Party.Role.MODERATOR;
				default -> Party.Role.MEMBER;
			};
			readList(party, legacyLine, role);
			return;
		}
		if (s.startsWith("You are not") && s.contains("in a party")
				|| s.equals("You left the party.")
				|| s.startsWith("You have been kicked from the party")
				|| s.startsWith("The party was disbanded")
				|| DISBANDED.matcher(s).matches()) {
			party.clear();
			return;
		}
		if ((m = JOINED_THEIRS.matcher(s)).matches()) {
			party.startList();
			party.put(m.group(1), Party.Role.LEADER, Party.Online.ONLINE);
			party.put(me, Party.Role.MEMBER, Party.Online.ONLINE);
			return;
		}
		if ((m = PARTYING_WITH.matcher(s)).matches()) {
			Matcher n = A_NAME.matcher(m.group(1));
			while (n.find()) {
				party.put(n.group(1), null, null);
			}
			return;
		}
		if ((m = JOINED.matcher(s)).matches() || (m = PF_JOINED.matcher(s)).matches()) {
			if (!party.inParty()) {
				// A party we weren't tracking yet (e.g. from before the game started): we're in it,
				// but who leads isn't known until /pl
				party.put(me, null, Party.Online.ONLINE);
			}
			party.put(m.group(1), null, Party.Online.ONLINE);
			return;
		}
		if ((m = LEFT.matcher(s)).matches() || (m = REMOVED.matcher(s)).matches()) {
			party.remove(m.group(1));
			return;
		}
		if ((m = KICKED_OFFLINE.matcher(s)).matches()) {
			Matcher n = A_NAME.matcher(m.group(1));
			while (n.find()) {
				party.remove(n.group(1));
			}
			return;
		}
		if ((m = TRANSFERRED.matcher(s)).matches()) {
			String to = m.group(1);
			String from = m.group(3);
			party.put(to, Party.Role.LEADER, null);
			if ("because".equals(m.group(2))) {
				party.remove(from); // "... because X left"
			} else {
				party.put(from, null, null);
			}
			return;
		}
		if ((m = PROMOTED.matcher(s)).matches()) {
			party.put(m.group(1), null, null);
			party.put(m.group(2), "Leader".equals(m.group(3)) ? Party.Role.LEADER : Party.Role.MODERATOR, null);
			return;
		}
		if ((m = DEMOTED.matcher(s)).matches()) {
			party.put(m.group(2), Party.Role.MEMBER, null);
			return;
		}
		if ((m = DISCONNECTED.matcher(s)).matches()) {
			party.put(m.group(1), s.startsWith("The party leader") ? Party.Role.LEADER : null, Party.Online.OFFLINE);
			return;
		}
		if ((m = REJOINED.matcher(s)).matches()) {
			party.put(m.group(1), null, Party.Online.ONLINE);
			return;
		}
		if ((m = INVITED.matcher(s)).matches()) {
			// The inviter is in the party; if we didn't know of one, the inviter made it and leads it
			if (!party.inParty()) {
				party.put(m.group(1), Party.Role.LEADER, Party.Online.ONLINE);
			}
			return;
		}
		if ((m = PARTY_CHAT.matcher(s)).matches()) {
			if (party.find(m.group(1)) == null) {
				party.put(m.group(1), null, Party.Online.ONLINE);
			}
		}
	}

	/**
	 * "Party Members: [VIP] A §a● B §c● " with colour codes: every ● ends one name, and the colour
	 * code right before it says online (green §a) or offline (red §c).
	 */
	private static void readList(Party party, String legacyLine, Party.Role role) {
		int colon = legacyLine.indexOf(':');
		int from = colon < 0 ? 0 : colon + 1;
		while (true) {
			int dot = legacyLine.indexOf('●', from);
			if (dot < 0) {
				break;
			}
			String chunk = legacyLine.substring(from, dot);
			Party.Online online = Party.Online.UNKNOWN;
			int code = chunk.lastIndexOf('§');
			if (code >= 0 && code + 1 < chunk.length()) {
				char c = Character.toLowerCase(chunk.charAt(code + 1));
				online = c == 'a' ? Party.Online.ONLINE : c == 'c' ? Party.Online.OFFLINE : Party.Online.UNKNOWN;
			}
			String name = lastName(TextUtil.clean(chunk));
			if (name != null) {
				party.put(name, role, online);
			}
			from = dot + 1;
		}
	}

	private static String lastName(String clean) {
		String name = null;
		Matcher n = A_NAME.matcher(clean);
		while (n.find()) {
			name = n.group(1);
		}
		return name;
	}
}

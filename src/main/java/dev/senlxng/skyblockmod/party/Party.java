package dev.senlxng.skyblockmod.party;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Who is in your Hypixel party, as far as the chat has told us. Pure Java: filled by
 * {@link PartyChat}, read by the Party Menu. {@link #version()} changes on every change, so a
 * screen only rebuilds when something really changed.
 */
public final class Party {
	public enum Role {
		LEADER, MODERATOR, MEMBER
	}

	/** Online state: known from {@code /pl} dots or (dis)connect lines, otherwise unknown. */
	public enum Online {
		ONLINE, OFFLINE, UNKNOWN
	}

	/** One person in the party. Mutable, only changed through {@link Party}. */
	public static final class Member {
		private final String name;
		private Role role;
		private Online online;

		Member(String name, Role role, Online online) {
			this.name = name;
			this.role = role;
			this.online = online;
		}

		public String name() {
			return name;
		}

		public Role role() {
			return role;
		}

		public Online online() {
			return online;
		}

		@Override
		public String toString() {
			return name + "(" + role + "," + online + ")";
		}
	}

	private final List<Member> members = new ArrayList<>();
	private final List<Member> view = Collections.unmodifiableList(members);
	private boolean inParty;
	private int version;

	public boolean inParty() {
		return inParty;
	}

	/** Leader first, then moderators, then members (in the order they were seen). */
	public List<Member> members() {
		return view;
	}

	public int version() {
		return version;
	}

	public int size() {
		return members.size();
	}

	/** The leader's name, or null if not known. */
	public String leader() {
		for (Member m : members) {
			if (m.role == Role.LEADER) {
				return m.name;
			}
		}
		return null;
	}

	public boolean isLeader(String name) {
		Member m = find(name);
		return m != null && m.role == Role.LEADER;
	}

	public Member find(String name) {
		if (name == null) {
			return null;
		}
		for (Member m : members) {
			if (m.name.equalsIgnoreCase(name)) {
				return m;
			}
		}
		return null;
	}

	// ------------------------------------------------------------ changes (used by PartyChat)

	/** Not in a party any more (left, kicked, disbanded, "not in a party"). */
	public void clear() {
		if (inParty || !members.isEmpty()) {
			members.clear();
			inParty = false;
			version++;
		}
	}

	/** A fresh full list is coming ({@code /pl}): forget who we knew. */
	void startList() {
		members.clear();
		inParty = true;
		version++;
	}

	/** Adds (or updates) someone. A null role keeps the old role (new people become members). */
	void put(String name, Role role, Online online) {
		if (name == null || name.isEmpty()) {
			return;
		}
		boolean changed = !inParty;
		inParty = true;
		Member m = find(name);
		if (m == null) {
			if (role == Role.LEADER) {
				demoteLeader();
			}
			members.add(new Member(name, role == null ? Role.MEMBER : role, online == null ? Online.UNKNOWN : online));
			changed = true;
		} else {
			if (role != null && role != m.role) {
				if (role == Role.LEADER) {
					demoteLeader();
				}
				m.role = role;
				changed = true;
			}
			if (online != null && online != m.online) {
				m.online = online;
				changed = true;
			}
		}
		if (changed) {
			sort();
			version++;
		}
	}

	void remove(String name) {
		Member m = find(name);
		if (m != null) {
			members.remove(m);
			version++;
		}
	}

	/** Only one leader: the old one becomes a moderator (Hypixel does that on promote / transfer). */
	private void demoteLeader() {
		for (Member m : members) {
			if (m.role == Role.LEADER) {
				m.role = Role.MODERATOR;
			}
		}
	}

	private void sort() {
		// Stable: leader, moderators, members; same role keeps the order they were seen in
		members.sort((a, b) -> Integer.compare(a.role.ordinal(), b.role.ordinal()));
	}

	@Override
	public String toString() {
		return (inParty ? "party " : "no party ") + members.toString().toLowerCase(Locale.ROOT);
	}
}

package dev.senlxng.skyblockmod.dungeon;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a party listed in the Party Finder menu. Its tooltip lists members like
 * " Steve: Archer (32)" (empty spots say " Empty"). Pure Java; pass lore lines without
 * colour codes.
 */
public final class PartyFinder {
	public enum DungeonClass {
		ARCHER("Archer"), BERSERK("Berserk"), HEALER("Healer"), MAGE("Mage"), TANK("Tank");

		public final String label;

		DungeonClass(String label) {
			this.label = label;
		}

		static DungeonClass of(String s) {
			for (DungeonClass c : values()) {
				if (c.label.equalsIgnoreCase(s)) {
					return c;
				}
			}
			return null;
		}
	}

	private static final Pattern MEMBER = Pattern.compile(
			"^\\s*([A-Za-z0-9_]{1,16}): (Archer|Berserk|Healer|Mage|Tank) \\((\\d+)\\)\\s*$");

	/** One listed member. */
	public record Member(String name, DungeonClass dungeonClass, int level) {
	}

	private PartyFinder() {
	}

	/** Members found in the lore (empty if this item isn't a party). */
	public static List<Member> members(List<String> lore) {
		List<Member> out = new ArrayList<>();
		for (String line : lore) {
			Matcher m = MEMBER.matcher(line);
			if (m.matches()) {
				out.add(new Member(m.group(1), DungeonClass.of(m.group(2)), Integer.parseInt(m.group(3))));
			}
		}
		return out;
	}

	/** Classes nobody in the party plays yet, in the usual order. */
	public static List<DungeonClass> missing(List<Member> members) {
		EnumSet<DungeonClass> left = EnumSet.allOf(DungeonClass.class);
		for (Member m : members) {
			left.remove(m.dungeonClass());
		}
		return new ArrayList<>(left);
	}

	/** "Missing: Healer, Tank", or "" when nothing is missing or no members were found. */
	public static String missingLine(List<String> lore) {
		List<Member> members = members(lore);
		if (members.isEmpty() || members.size() >= 5) {
			return "";
		}
		List<DungeonClass> miss = missing(members);
		if (miss.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder("Missing: ");
		for (int i = 0; i < miss.size(); i++) {
			sb.append(i == 0 ? "" : ", ").append(miss.get(i).label);
		}
		return sb.toString();
	}
}

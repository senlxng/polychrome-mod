package dev.senlxng.skyblockmod.profile;

import dev.senlxng.skyblockmod.dungeon.Gear;
import dev.senlxng.skyblockmod.skyblock.Skill;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * The Compare page (0.5.24-alpha): only the differences between you and another player,
 * biggest gaps first. Pure. A number only counts when both sides know it (hidden API parts
 * are left out). Gear compares what each slot is worth, and lists the item names.
 */
public final class ProfileCompare {
	public enum Group {
		STATS("Stats"), SKILLS("Skills"), SLAYERS("Slayers"), MONEY("Money"), GEAR("Gear");

		public final String label;

		Group(String label) {
			this.label = label;
		}
	}

	/**
	 * One difference. {@code mine}/{@code theirs} are the numbers, {@code mineText}/{@code theirsText}
	 * what to show; {@code gap} = 0..1, how big the difference is (for sorting). {@code ahead} =
	 * the other player has more.
	 */
	public record Diff(Group group, String label, double mine, double theirs, String mineText, String theirsText,
			double gap) {
		public boolean theyAreAhead() {
			return theirs > mine;
		}
	}

	private ProfileCompare() {
	}

	/** Differences, biggest gap first. {@code price} by SkyBlock id (NaN = unknown) for gear and net worth. */
	public static List<Diff> compare(ProfileData me, ProfileData them, ToDoubleFunction<String> price) {
		List<Diff> out = new ArrayList<>();
		num(out, Group.STATS, "SkyBlock level", me.skyblockLevel, them.skyblockLevel, 0);
		num(out, Group.STATS, "Catacombs", me.cataLevel, them.cataLevel, 1);
		if (!me.skillsHidden && !them.skillsHidden) {
			num(out, Group.SKILLS, "Skill average", me.skillAverage, them.skillAverage, 1);
			for (Skill s : Skill.VALUES) {
				Double a = me.skills.get(s);
				Double b = them.skills.get(s);
				if (a != null && b != null && s != Skill.SOCIAL) {
					num(out, Group.SKILLS, s.displayName, a, b, 1);
				}
			}
		}
		for (Map.Entry<String, Double> e : them.classes.entrySet()) {
			Double a = me.classes.get(e.getKey());
			if (a != null) {
				num(out, Group.STATS, e.getKey(), a, e.getValue(), 1);
			}
		}
		num(out, Group.STATS, "Secrets", me.secrets < 0 ? Double.NaN : me.secrets, them.secrets < 0 ? Double.NaN : them.secrets, 0);
		num(out, Group.STATS, "Heart of the Mountain", me.hotmLevel < 0 ? Double.NaN : me.hotmLevel,
				them.hotmLevel < 0 ? Double.NaN : them.hotmLevel, 0);
		num(out, Group.STATS, "Fairy souls", me.fairySouls < 0 ? Double.NaN : me.fairySouls,
				them.fairySouls < 0 ? Double.NaN : them.fairySouls, 0);
		for (ProfileData.Slayer t : them.slayers) {
			for (ProfileData.Slayer m : me.slayers) {
				if (m.type() == t.type() && m.xp() != t.xp()) {
					String name = t.type().bossName.split(" ")[0];
					out.add(new Diff(Group.SLAYERS, name, m.xp(), t.xp(), "Lv" + m.level() + " " + compact(m.xp()),
							"Lv" + t.level() + " " + compact(t.xp()), gap(m.xp(), t.xp())));
				}
			}
		}
		num(out, Group.MONEY, "Purse", me.purse, them.purse, -1);
		if (!me.bankHidden && !them.bankHidden) {
			num(out, Group.MONEY, "Bank", me.bank, them.bank, -1);
		}
		if (!me.inventoryHidden && !them.inventoryHidden) {
			num(out, Group.MONEY, "Net worth (rough)", me.netWorth(price)[2], them.netWorth(price)[2], -1);
			String[] armor = {"Boots", "Leggings", "Chestplate", "Helmet"};
			for (int i = 3; i >= 0; i--) {
				slot(out, armor[i], at(me.armor, i), at(them.armor, i), price);
			}
			String[] equip = {"Necklace", "Cloak", "Belt", "Gloves"};
			for (int i = 0; i < 4; i++) {
				slot(out, equip[i], at(me.equipment, i), at(them.equipment, i), price);
			}
			slot(out, "Best hotbar item", best(me.inventory, 9, price), best(them.inventory, 9, price), price);
			num(out, Group.GEAR, "Accessories", me.accessories.size(), them.accessories.size(), 0);
		}
		num(out, Group.GEAR, "Pets", me.pets.size(), them.pets.size(), 0);
		out.sort((a, b) -> Double.compare(b.gap, a.gap));
		return out;
	}

	/** decimals -1 = coins (compact). Equal or unknown numbers are left out. */
	private static void num(List<Diff> out, Group g, String label, double a, double b, int decimals) {
		if (Double.isNaN(a) || Double.isNaN(b)) {
			return;
		}
		String ta = text(a, decimals);
		String tb = text(b, decimals);
		if (ta.equals(tb)) {
			return;
		}
		out.add(new Diff(g, label, a, b, ta, tb, gap(a, b)));
	}

	private static void slot(List<Diff> out, String label, Gear.Item a, Gear.Item b, ToDoubleFunction<String> price) {
		String na = a == null ? "-" : Gear.cleanName(a.name());
		String nb = b == null ? "-" : Gear.cleanName(b.name());
		if (na.equals(nb)) {
			return;
		}
		double va = value(a, price);
		double vb = value(b, price);
		// Different items worth the same (or unknown) still show, as a small gap
		double gp = Math.max(0.05, Double.isNaN(va) || Double.isNaN(vb) ? 0.05 : gap(va, vb));
		out.add(new Diff(Group.GEAR, label, nz(va), nz(vb), na, nb, gp));
	}

	private static Gear.Item best(List<Gear.Item> items, int n, ToDoubleFunction<String> price) {
		Gear.Item best = null;
		double bv = -1;
		for (int i = 0; i < Math.min(n, items.size()); i++) {
			Gear.Item it = items.get(i);
			double v = nz(value(it, price));
			if (it != null && v > bv) {
				best = it;
				bv = v;
			}
		}
		return best;
	}

	private static double value(Gear.Item it, ToDoubleFunction<String> price) {
		return it == null || it.id().isEmpty() ? Double.NaN : price.applyAsDouble(it.id());
	}

	/** 0 = same, 1 = one side has nothing. */
	static double gap(double a, double b) {
		double hi = Math.max(Math.abs(a), Math.abs(b));
		return hi <= 0 ? 0 : Math.abs(a - b) / hi;
	}

	private static double nz(double v) {
		return Double.isNaN(v) ? 0 : v;
	}

	private static Gear.Item at(List<Gear.Item> l, int i) {
		return i < l.size() ? l.get(i) : null;
	}

	private static String text(double v, int decimals) {
		if (decimals < 0) {
			return compact(v);
		}
		return decimals == 0 ? String.valueOf((long) Math.floor(v))
				: String.format(java.util.Locale.ROOT, "%." + decimals + "f", v);
	}

	/** 1234567 -> "1.2M". */
	static String compact(double v) {
		double a = Math.abs(v);
		String[] units = {"", "k", "M", "B", "T"};
		int u = 0;
		while (a >= 1000 && u < units.length - 1) {
			a /= 1000;
			u++;
		}
		String s = u == 0 ? String.valueOf((long) a) : String.format(java.util.Locale.ROOT, a < 10 ? "%.1f" : "%.0f", a);
		return (v < 0 ? "-" : "") + s + units[u];
	}
}

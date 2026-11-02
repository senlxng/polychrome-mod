package dev.senlxng.skyblockmod.qol;

import dev.senlxng.skyblockmod.alchemy.EffectText;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Item ability cooldowns, pure Java. An item's lore names its ability and cooldown (written
 * from memory, unverified live):
 * <pre>
 * "Ability: Wither Impact  RIGHT CLICK"   ...   "Cooldown: 5s"   (or "Cooldown: 1m 30s")
 * </pre>
 * Hypixel's chat "This ability is on cooldown for 3s." corrects the time left.
 */
public final class Cooldowns {
	private static final Pattern ABILITY = Pattern.compile("^Ability: (.+?)\\s+(RIGHT CLICK|LEFT CLICK|SNEAK|RIGHT CLICK SNEAK)\\b");
	private static final Pattern COOLDOWN = Pattern.compile("^Cooldown:\\s*(.+)$");
	private static final Pattern ON_COOLDOWN = Pattern.compile("This ability is on cooldown for (\\d+(?:\\.\\d+)?)s");

	/** What an item's lore says about its ability. */
	public record Ability(String name, String trigger, double seconds) {
		public boolean rightClick() {
			return trigger.startsWith("RIGHT");
		}
	}

	/** One running cooldown. */
	public static final class Entry {
		public final String name;
		public long endsAt;
		public double total;

		Entry(String name) {
			this.name = name;
		}

		public double left(long now) {
			return Math.max(0, (endsAt - now) / 1000.0);
		}
	}

	private final List<Entry> entries = new ArrayList<>();

	/** The first ability with a cooldown in this lore, or null. */
	public static Ability ability(List<String> lore) {
		String name = null;
		String trigger = null;
		for (String raw : lore) {
			String l = raw.trim();
			Matcher a = ABILITY.matcher(l);
			if (a.find()) {
				name = a.group(1).trim();
				trigger = a.group(2);
				continue;
			}
			Matcher c = COOLDOWN.matcher(l);
			if (c.find() && name != null) {
				double s = EffectText.duration(c.group(1).trim());
				if (!Double.isNaN(s) && s > 0) {
					return new Ability(name, trigger, s);
				}
			}
		}
		return null;
	}

	/** Seconds from "This ability is on cooldown for 3s.", NaN otherwise. */
	public static double onCooldown(String chat) {
		Matcher m = ON_COOLDOWN.matcher(chat);
		return m.find() ? Double.parseDouble(m.group(1)) : Double.NaN;
	}

	/** You used an ability: starts its cooldown unless it's already running. Returns true if started. */
	public boolean used(String name, double seconds, long now) {
		Entry e = find(name);
		if (e != null && e.endsAt > now) {
			return false;
		}
		if (e == null) {
			e = new Entry(name);
			entries.add(e);
		}
		e.total = seconds;
		e.endsAt = now + Math.round(seconds * 1000);
		return true;
	}

	/** Hypixel says it's still on cooldown for {@code seconds}: correct the time left. */
	public void sync(String name, double seconds, long now) {
		Entry e = find(name);
		if (e == null) {
			e = new Entry(name);
			e.total = seconds;
			entries.add(e);
		}
		e.endsAt = now + Math.round(seconds * 1000);
		e.total = Math.max(e.total, seconds);
	}

	/** Running cooldowns, soonest ready first (finished ones are dropped). */
	public List<Entry> active(long now) {
		entries.removeIf(e -> e.endsAt <= now);
		entries.sort((a, b) -> Long.compare(a.endsAt, b.endsAt));
		return entries;
	}

	public Entry find(String name) {
		for (Entry e : entries) {
			if (e.name.equals(name)) {
				return e;
			}
		}
		return null;
	}

	/** Forget one (the ability didn't fire, e.g. not enough mana). */
	public void cancel(String name) {
		entries.removeIf(e -> e.name.equals(name));
	}

	public void clear() {
		entries.clear();
	}
}

package dev.senlxng.skyblockmod.chat;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Hiding repetitive chat messages (0.5.19). Pure Java.
 * <ul>
 * <li>{@link #likeRule}: a filter rule that matches a message and every message like it, where
 * only the numbers change ("You found 3 Mithril" -> also "You found 12 Mithril").</li>
 * <li>{@link Buttons}: the ✖ button beside a message runs {@code /polychrome filter hide <id>};
 * the id points here to the rule for that message (the last {@link Buttons#SIZE} messages).</li>
 * <li>{@link Repeats}: the exact same message again within a time window.</li>
 * </ul>
 */
public final class ChatHide {
	private ChatHide() {
	}

	/** "regex:^You found [\d,.]+ Mithril!$" for "You found 3 Mithril!" (the line as matched: cleaned). */
	public static String likeRule(String line) {
		StringBuilder b = new StringBuilder("regex:^");
		int i = 0;
		while (i < line.length()) {
			char c = line.charAt(i);
			if (Character.isDigit(c)) {
				int j = i;
				while (j < line.length() && (Character.isDigit(line.charAt(j))
						|| ((line.charAt(j) == ',' || line.charAt(j) == '.') && j + 1 < line.length() && Character.isDigit(line.charAt(j + 1))))) {
					j++;
				}
				b.append("[\\d,.]+");
				i = j;
				continue;
			}
			if ("\\^$.|?*+()[]{}".indexOf(c) >= 0) {
				b.append('\\');
			}
			b.append(c);
			i++;
		}
		return b.append('$').toString();
	}

	/**
	 * A rule as people read it: a "like this" rule becomes its message with # where numbers go
	 * ("You found # Mithril Powder!"); any other rule stays as typed.
	 */
	public static String pretty(String rule) {
		if (!rule.startsWith("regex:^") || !rule.endsWith("$")) {
			return rule;
		}
		String body = rule.substring(7, rule.length() - 1).replace("[\\d,.]+", "#");
		StringBuilder b = new StringBuilder(body.length());
		for (int i = 0; i < body.length(); i++) {
			char c = body.charAt(i);
			if (c == '\\' && i + 1 < body.length()) {
				c = body.charAt(++i);
			}
			b.append(c);
		}
		return b.toString();
	}

	/** Rules waiting behind the ✖ buttons of recent messages. */
	public static final class Buttons {
		public static final int SIZE = 500;
		private final String[] rules = new String[SIZE];
		private final String[] samples = new String[SIZE];
		private int next = 1;

		/** Remembers the rule for a message; returns the id its button uses. */
		public synchronized int offer(String rule, String sample) {
			int id = next++;
			rules[id % SIZE] = rule;
			samples[id % SIZE] = sample;
			return id;
		}

		/** The rule for a button id, or null when that message is too old. */
		public synchronized String rule(int id) {
			return id > 0 && id < next && next - id <= SIZE ? rules[id % SIZE] : null;
		}

		public synchronized String sample(int id) {
			return id > 0 && id < next && next - id <= SIZE ? samples[id % SIZE] : null;
		}
	}

	/** The same message again within a window (the last 300 different messages are kept). */
	public static final class Repeats {
		private final Map<String, Long> seen = new LinkedHashMap<>(64, 0.75f, true) {
			@Override
			protected boolean removeEldestEntry(Map.Entry<String, Long> e) {
				return size() > 300;
			}
		};

		/** True when {@code line} was already shown less than {@code windowMs} ago; remembers it either way. */
		public boolean repeated(String line, long now, long windowMs) {
			Long last = seen.get(line);
			if (last != null && now - last < windowMs) {
				return true; // keep the first time: a steady stream stays hidden until it pauses
			}
			seen.put(line, now);
			return false;
		}

		public void clear() {
			seen.clear();
		}
	}
}

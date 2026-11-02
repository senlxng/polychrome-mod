package dev.senlxng.skyblockmod.chat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Rules that hide chat lines. A rule is either plain text (the line contains it, ignoring
 * case) or {@code regex:<pattern>} (searched in the line). Lines are matched after colour
 * codes are removed. Pure Java.
 */
public final class ChatRules {
	public static final int MAX = 100;

	/** One rule and how often it hid something this session. */
	public static final class Rule {
		public final String text;
		final Pattern regex;
		final String lower;
		public int hits;

		Rule(String text, Pattern regex) {
			this.text = text;
			this.regex = regex;
			this.lower = regex == null ? text.toLowerCase(Locale.ROOT) : null;
		}

		boolean matches(String line, String lowerLine) {
			return regex != null ? regex.matcher(line).find() : lowerLine.contains(lower);
		}
	}

	private final List<Rule> rules = new ArrayList<>();

	public List<Rule> all() {
		return Collections.unmodifiableList(rules);
	}

	public int size() {
		return rules.size();
	}

	/**
	 * Adds a rule. Returns null on success, else why not (bad regex, duplicate, full, empty).
	 */
	public String add(String text) {
		String t = text == null ? "" : text.trim();
		if (t.isEmpty() || t.equalsIgnoreCase("regex:")) {
			return "the rule is empty";
		}
		if (rules.size() >= MAX) {
			return "there are already " + MAX + " rules";
		}
		for (Rule r : rules) {
			if (r.text.equalsIgnoreCase(t)) {
				return "that rule already exists";
			}
		}
		Pattern p = null;
		if (t.regionMatches(true, 0, "regex:", 0, 6)) {
			try {
				p = Pattern.compile(t.substring(6).trim());
			} catch (PatternSyntaxException e) {
				return "the regex has an error: " + e.getDescription();
			}
		}
		rules.add(new Rule(t, p));
		return null;
	}

	/** Removes by number (1-based, as listed) or by exact text. */
	public Rule remove(String numberOrText) {
		String s = numberOrText.trim();
		try {
			int n = Integer.parseInt(s);
			if (n >= 1 && n <= rules.size()) {
				return rules.remove(n - 1);
			}
		} catch (NumberFormatException ignored) {
			// not a number: match the text
		}
		for (int i = 0; i < rules.size(); i++) {
			if (rules.get(i).text.equalsIgnoreCase(s)) {
				return rules.remove(i);
			}
		}
		return null;
	}

	public void clear() {
		rules.clear();
	}

	/** The first rule that matches the cleaned line (counting the hit), or null. */
	public Rule match(String line) {
		if (rules.isEmpty()) {
			return null;
		}
		String lower = line.toLowerCase(Locale.ROOT);
		for (Rule r : rules) {
			if (r.matches(line, lower)) {
				r.hits++;
				return r;
			}
		}
		return null;
	}
}

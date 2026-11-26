package dev.senlxng.skyblockmod.ui;

import java.util.Locale;

/**
 * A small calculator, pure Java: + - * / ^ % and brackets, "x" and "×" for times, "÷" for divide,
 * commas as thousands separators, and k / m / b / t after a number (1.5m = 1,500,000; "s" =
 * a stack of 64). Used by every search box: typing "64*5" shows "= 320", and a "=" at the end puts
 * the answer in the box.
 */
public final class Calc {
	private final String s;
	private int i;

	private Calc(String s) {
		this.s = s;
	}

	/**
	 * The value of {@code text}, or NaN if it isn't a sum. A plain number ("1500", "2.5k") is not a
	 * sum: {@link #isSum} says whether there's something to work out.
	 */
	public static double eval(String text) {
		if (text == null) {
			return Double.NaN;
		}
		String t = text.trim().toLowerCase(Locale.ROOT).replace("×", "*").replace("÷", "/");
		if (t.isEmpty()) {
			return Double.NaN;
		}
		Calc c = new Calc(t);
		try {
			double v = c.sum();
			c.skip();
			return c.i == c.s.length() && Double.isFinite(v) ? v : Double.NaN;
		} catch (RuntimeException e) {
			return Double.NaN;
		}
	}

	/** True when the text is a sum worth showing an answer for: it works out and has an operator or a k/m/b. */
	public static boolean isSum(String text) {
		if (text == null || Double.isNaN(eval(text))) {
			return false;
		}
		String t = text.trim().toLowerCase(Locale.ROOT);
		boolean digit = false;
		for (int k = 0; k < t.length(); k++) {
			char ch = t.charAt(k);
			if (Character.isDigit(ch)) {
				digit = true;
			}
			if (k > 0 && "+-*/^%x×÷(".indexOf(ch) >= 0) {
				return digit || ch == '(';
			}
			if ("kmbts".indexOf(ch) >= 0 && k > 0 && Character.isDigit(t.charAt(k - 1))) {
				return true;
			}
		}
		return false;
	}

	/** "320", "1,234.57", "1.5M (1,500,000)". */
	public static String format(double v) {
		if (Double.isNaN(v)) {
			return "?";
		}
		double r = Math.round(v * 100) / 100.0;
		String plain;
		if (r == Math.rint(r) && Math.abs(r) < 1e15) {
			plain = String.format(Locale.ROOT, "%,d", (long) r);
		} else {
			plain = String.format(Locale.ROOT, "%,.2f", r);
		}
		return plain;
	}

	/** What goes in the box when you finish with "=": no separators, at most 2 decimals. */
	public static String plain(double v) {
		double r = Math.round(v * 100) / 100.0;
		if (r == Math.rint(r) && Math.abs(r) < 1e15) {
			return Long.toString((long) r);
		}
		return String.format(Locale.ROOT, "%.2f", r);
	}

	// sum := product (('+' | '-') product)*
	private double sum() {
		double v = product();
		while (true) {
			skip();
			if (eat('+')) {
				v += product();
			} else if (eat('-')) {
				v -= product();
			} else {
				return v;
			}
		}
	}

	// product := power (('*' | 'x' | '/' | '%') power)*  ; "%" right after a number is percent
	private double product() {
		double v = power();
		while (true) {
			skip();
			if (eat('*') || eat('x')) {
				v *= power();
			} else if (eat('/')) {
				v /= power();
			} else if (peek() == '%' && i + 1 < s.length() && nextIsValue(i + 1)) {
				i++;
				v %= power();
			} else {
				return v;
			}
		}
	}

	private boolean nextIsValue(int k) {
		while (k < s.length() && s.charAt(k) == ' ') {
			k++;
		}
		return k < s.length() && (Character.isDigit(s.charAt(k)) || s.charAt(k) == '(' || s.charAt(k) == '.');
	}

	// power := unary ('^' power)?
	private double power() {
		double base = unary();
		skip();
		if (eat('^')) {
			return Math.pow(base, power());
		}
		return base;
	}

	private double unary() {
		skip();
		if (eat('-')) {
			return -unary();
		}
		if (eat('+')) {
			return unary();
		}
		return atom();
	}

	private double atom() {
		skip();
		double v;
		if (eat('(')) {
			v = sum();
			skip();
			if (!eat(')')) {
				throw new IllegalArgumentException("missing )");
			}
		} else {
			int start = i;
			while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.' || s.charAt(i) == ',')) {
				i++;
			}
			if (start == i) {
				throw new IllegalArgumentException("number expected");
			}
			v = Double.parseDouble(s.substring(start, i).replace(",", ""));
		}
		// Suffixes: k m b t, s (stack of 64), % (percent)
		if (i < s.length()) {
			char c = s.charAt(i);
			double mult = switch (c) {
				case 'k' -> 1e3;
				case 'm' -> 1e6;
				case 'b' -> 1e9;
				case 't' -> 1e12;
				case 's' -> 64;
				default -> 0;
			};
			if (mult != 0) {
				i++;
				v *= mult;
			} else if (c == '%' && !nextIsValue(i + 1)) {
				i++;
				v /= 100;
			}
		}
		return v;
	}

	private char peek() {
		return i < s.length() ? s.charAt(i) : 0;
	}

	private boolean eat(char c) {
		if (i < s.length() && s.charAt(i) == c) {
			i++;
			return true;
		}
		return false;
	}

	private void skip() {
		while (i < s.length() && s.charAt(i) == ' ') {
			i++;
		}
	}
}

package dev.senlxng.skyblockmod.hotkey;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * One rule hotkey (0.5.14), built like a Scratch script:
 * <pre>
 * when [key] is pressed
 *   if &lt;cond&gt; and &lt;cond&gt;  -> action
 *   else if &lt;cond&gt;          -> action
 *   else                    -> action
 * </pre>
 * The first "if" whose conditions hold wins; one press = at most ONE action (a command, a chat
 * line or a feature toggle). There are no waits, repeats or chains on purpose (Hypixel rules).
 * <p>
 * While a menu is open only branches with a (not inverted) "menu open called" block are tried,
 * and "else" never runs: so keys stay quiet in menus unless you asked for them there.
 * Pure: no Minecraft classes, tested in {@code HotkeyRuleTest}.
 */
public final class HotkeyRule {
	public static final int NO_KEY = -1;
	public static final int MAX_TEXT = 256;
	public static final int MAX_BRANCHES = 12;
	public static final int MAX_CONDITIONS = 8;

	/** What goes in a block's white slot. */
	public enum Slot {
		NONE, TEXT, NUMBER, ISLAND, KEY, FEATURE
	}

	/** Condition blocks (the green/blue hexagons in Scratch). */
	public enum CondType {
		ON_SKYBLOCK("on SkyBlock", "", Slot.NONE),
		ISLAND("on island", "", Slot.ISLAND),
		AREA("in area", "", Slot.TEXT),
		HOLDING("holding", "", Slot.TEXT),
		KEY_HELD("also holding key", "", Slot.KEY),
		SNEAKING("sneaking", "", Slot.NONE),
		IN_PARTY("in a party", "", Slot.NONE),
		SLAYER("slayer quest active", "", Slot.NONE),
		HEALTH_BELOW("health below", "%", Slot.NUMBER),
		MENU("menu open called", "", Slot.TEXT),
		SIDEBAR("sidebar shows", "", Slot.TEXT),
		TAB("tab list shows", "", Slot.TEXT);

		public final String label;
		public final String suffix;
		public final Slot slot;

		CondType(String label, String suffix, Slot slot) {
			this.label = label;
			this.suffix = suffix;
			this.slot = slot;
		}

		/** The slot's starting value for a new block. */
		public String defaultValue() {
			return switch (slot) {
				case ISLAND -> "Hub";
				case NUMBER -> "50";
				case KEY -> "225"; // left shift (SDL scancode, Minecraft 26.3+)
				default -> "";
			};
		}

		static CondType parse(String s) {
			for (CondType t : values()) {
				if (t.name().equalsIgnoreCase(s)) {
					return t;
				}
			}
			return null;
		}
	}

	/** Action blocks (the stack blocks inside an "if"). */
	public enum ActType {
		COMMAND("send command /", Slot.TEXT),
		CHAT("say in chat", Slot.TEXT),
		TOGGLE("turn on/off feature", Slot.FEATURE),
		NOTHING("do nothing", Slot.NONE);

		public final String label;
		public final Slot slot;

		ActType(String label, Slot slot) {
			this.label = label;
			this.slot = slot;
		}

		static ActType parse(String s) {
			for (ActType t : values()) {
				if (t.name().equalsIgnoreCase(s)) {
					return t;
				}
			}
			return null;
		}
	}

	/** One condition block. {@code not} flips it ("not sneaking"). */
	public static final class Condition {
		public CondType type;
		public boolean not;
		public String value;

		public Condition(CondType type, boolean not, String value) {
			this.type = type;
			this.not = not;
			this.value = clean(value);
		}

		public void setType(CondType t) {
			if (t != type) {
				type = t;
				value = t.defaultValue();
			}
		}

		public boolean test(HotkeyFacts f) {
			return not != raw(f);
		}

		private boolean raw(HotkeyFacts f) {
			String want = value.trim().toLowerCase(Locale.ROOT);
			return switch (type) {
				case ON_SKYBLOCK -> f.onSkyblock();
				case ISLAND -> !want.isEmpty() && lower(f.island()).equals(want);
				case AREA -> want.isEmpty() || lower(f.area()).contains(want);
				case HOLDING -> want.isEmpty() ? !f.held().isEmpty() : lower(f.held()).contains(want);
				case KEY_HELD -> {
					int k = parseInt(value, NO_KEY);
					yield k != NO_KEY && f.keyDown(k);
				}
				case SNEAKING -> f.sneaking();
				case IN_PARTY -> f.inParty();
				case SLAYER -> f.slayerActive();
				case HEALTH_BELOW -> f.healthPercent() < parseInt(value, 50);
				case MENU -> f.menuTitle() != null && (want.isEmpty() || lower(f.menuTitle()).contains(want));
				case SIDEBAR -> want.isEmpty() || f.sidebarHas(want);
				case TAB -> want.isEmpty() || f.tabHas(want);
			};
		}

		Condition copy() {
			return new Condition(type, not, value);
		}
	}

	/** One action block. */
	public static final class Action {
		public ActType type;
		public String value;

		public Action(ActType type, String value) {
			this.type = type;
			this.value = clean(value);
		}

		public void setType(ActType t) {
			if (t != type) {
				type = t;
				value = "";
			}
		}

		/** The command to send without its slash, "" if empty. */
		public String command() {
			String v = value.trim();
			while (v.startsWith("/")) {
				v = v.substring(1).trim();
			}
			return v;
		}

		/** True if pressing would actually do something. */
		public boolean doesSomething() {
			return switch (type) {
				case COMMAND -> !command().isEmpty();
				case CHAT, TOGGLE -> !value.isBlank();
				case NOTHING -> false;
			};
		}

		/** Short text for chat feedback and the rule list. */
		public String describe() {
			return switch (type) {
				case COMMAND -> "/" + command();
				case CHAT -> "say \"" + value.trim() + "\"";
				case TOGGLE -> "toggle " + value.trim();
				case NOTHING -> "nothing";
			};
		}
	}

	/** An "if" (or "else if") block: its conditions and the one action it runs. */
	public static final class Branch {
		public final List<Condition> conditions = new ArrayList<>();
		/** False = every condition must hold ("and"); true = any one is enough ("or"). */
		public boolean any;
		public Action action = new Action(ActType.COMMAND, "");

		/** True if this branch may run while a menu is open. */
		public boolean worksInMenus() {
			for (Condition c : conditions) {
				if (c.type == CondType.MENU && !c.not) {
					return true;
				}
			}
			return false;
		}

		public boolean matches(HotkeyFacts f) {
			if (f.menuTitle() != null && !worksInMenus()) {
				return false;
			}
			if (conditions.isEmpty()) {
				return true;
			}
			for (Condition c : conditions) {
				boolean ok = c.test(f);
				if (any && ok) {
					return true;
				}
				if (!any && !ok) {
					return false;
				}
			}
			return !any;
		}
	}

	public String name;
	public int key = NO_KEY;
	public boolean enabled = true;
	public final List<Branch> branches = new ArrayList<>();
	/** The "else" action; ignored inside menus. */
	public Action otherwise = new Action(ActType.NOTHING, "");

	public HotkeyRule(String name) {
		this.name = clean(name).isBlank() ? "Hotkey" : clean(name);
	}

	/** A fresh rule with one empty "if" block, ready to fill in. */
	public static HotkeyRule starter(String name) {
		HotkeyRule r = new HotkeyRule(name);
		Branch b = new Branch();
		b.conditions.add(new Condition(CondType.ON_SKYBLOCK, false, ""));
		r.branches.add(b);
		return r;
	}

	/**
	 * The action this press runs, or null for none. {@code inMenu} branches need a "menu open
	 * called" block; "else" never runs in a menu.
	 */
	public Action pick(HotkeyFacts f) {
		int i = pickIndex(f);
		return i < 0 ? null : i < branches.size() ? branches.get(i).action : otherwise;
	}

	/**
	 * Which block would run: a branch index, {@code branches.size()} for "else", -1 for none
	 * (the editor lights that block up).
	 */
	public int pickIndex(HotkeyFacts f) {
		if (!enabled) {
			return -1;
		}
		for (int i = 0; i < branches.size(); i++) {
			if (branches.get(i).matches(f)) {
				return i;
			}
		}
		return f.menuTitle() == null ? branches.size() : -1;
	}

	/** True if some branch can fire inside a menu (the module then also watches the key in menus). */
	public boolean worksInMenus() {
		for (Branch b : branches) {
			if (b.worksInMenus()) {
				return true;
			}
		}
		return false;
	}

	public HotkeyRule copy(String newName) {
		HotkeyRule r = fromJson(toJson());
		r.name = clean(newName);
		r.key = NO_KEY;
		return r;
	}

	// ---- JSON ----

	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		o.addProperty("name", name);
		o.addProperty("key", key);
		o.addProperty("enabled", enabled);
		JsonArray bs = new JsonArray();
		for (Branch b : branches) {
			JsonObject bo = new JsonObject();
			bo.addProperty("any", b.any);
			JsonArray cs = new JsonArray();
			for (Condition c : b.conditions) {
				JsonObject co = new JsonObject();
				co.addProperty("type", c.type.name());
				if (c.not) {
					co.addProperty("not", true);
				}
				if (!c.value.isEmpty()) {
					co.addProperty("value", c.value);
				}
				cs.add(co);
			}
			bo.add("if", cs);
			bo.add("do", action(b.action));
			bs.add(bo);
		}
		o.add("branches", bs);
		o.add("else", action(otherwise));
		return o;
	}

	private static JsonObject action(Action a) {
		JsonObject o = new JsonObject();
		o.addProperty("type", a.type.name());
		if (!a.value.isEmpty()) {
			o.addProperty("value", a.value);
		}
		return o;
	}

	/** Reads a rule; unknown blocks are skipped, never throws on bad data (returns a blank rule). */
	public static HotkeyRule fromJson(JsonElement e) {
		if (e == null || !e.isJsonObject()) {
			return new HotkeyRule("Hotkey");
		}
		JsonObject o = e.getAsJsonObject();
		HotkeyRule r = new HotkeyRule(str(o, "name", "Hotkey"));
		r.key = o.has("key") && o.get("key").isJsonPrimitive() ? safeInt(o.get("key")) : NO_KEY;
		r.enabled = !o.has("enabled") || bool(o.get("enabled"));
		if (o.has("branches") && o.get("branches").isJsonArray()) {
			for (JsonElement be : o.getAsJsonArray("branches")) {
				if (!be.isJsonObject() || r.branches.size() >= MAX_BRANCHES) {
					continue;
				}
				JsonObject bo = be.getAsJsonObject();
				Branch b = new Branch();
				b.any = bo.has("any") && bool(bo.get("any"));
				if (bo.has("if") && bo.get("if").isJsonArray()) {
					for (JsonElement ce : bo.getAsJsonArray("if")) {
						if (!ce.isJsonObject() || b.conditions.size() >= MAX_CONDITIONS) {
							continue;
						}
						JsonObject co = ce.getAsJsonObject();
						CondType t = CondType.parse(str(co, "type", ""));
						if (t != null) {
							b.conditions.add(new Condition(t, co.has("not") && bool(co.get("not")), str(co, "value", "")));
						}
					}
				}
				Action a = readAction(bo.get("do"));
				b.action = a != null ? a : new Action(ActType.NOTHING, "");
				r.branches.add(b);
			}
		}
		Action other = readAction(o.get("else"));
		if (other != null) {
			r.otherwise = other;
		}
		return r;
	}

	private static Action readAction(JsonElement e) {
		if (e == null || !e.isJsonObject()) {
			return null;
		}
		JsonObject o = e.getAsJsonObject();
		ActType t = ActType.parse(str(o, "type", ""));
		return t == null ? null : new Action(t, str(o, "value", ""));
	}

	private static String str(JsonObject o, String k, String def) {
		JsonElement e = o.get(k);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : def;
	}

	private static boolean bool(JsonElement e) {
		return e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean() && e.getAsBoolean();
	}

	private static int safeInt(JsonElement e) {
		try {
			return e.getAsInt();
		} catch (RuntimeException ex) {
			return NO_KEY;
		}
	}

	// ---- helpers ----

	/** One line, no § codes, at most {@link #MAX_TEXT} characters. */
	public static String clean(String s) {
		if (s == null) {
			return "";
		}
		String t = s.replace('\n', ' ').replace('\r', ' ').replace("§", "");
		return t.length() > MAX_TEXT ? t.substring(0, MAX_TEXT) : t;
	}

	static int parseInt(String s, int def) {
		try {
			return Integer.parseInt(s.trim());
		} catch (RuntimeException e) {
			return def;
		}
	}

	private static String lower(String s) {
		return s == null ? "" : s.toLowerCase(Locale.ROOT);
	}
}

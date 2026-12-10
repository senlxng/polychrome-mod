package dev.senlxng.skyblockmod.hotkey;

import dev.senlxng.skyblockmod.hotkey.HotkeyRule.ActType;
import dev.senlxng.skyblockmod.hotkey.HotkeyRule.Action;
import dev.senlxng.skyblockmod.hotkey.HotkeyRule.Branch;
import dev.senlxng.skyblockmod.hotkey.HotkeyRule.CondType;
import dev.senlxng.skyblockmod.hotkey.HotkeyRule.Condition;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HotkeyRuleTest {
	/** A fake game state. */
	static final class Facts implements HotkeyFacts {
		boolean skyblock = true;
		String island = "Hub";
		String area = "Village";
		String held = "";
		Set<Integer> keys = new HashSet<>();
		boolean sneaking;
		boolean party;
		boolean slayer;
		float health = 100;
		String menu;
		String sidebar = "";
		String tab = "";

		@Override public boolean onSkyblock() { return skyblock; }
		@Override public String island() { return island; }
		@Override public String area() { return area; }
		@Override public String held() { return held; }
		@Override public boolean keyDown(int key) { return keys.contains(key); }
		@Override public boolean sneaking() { return sneaking; }
		@Override public boolean inParty() { return party; }
		@Override public boolean slayerActive() { return slayer; }
		@Override public float healthPercent() { return health; }
		@Override public String menuTitle() { return menu; }
		@Override public boolean sidebarHas(String lower) { return sidebar.toLowerCase().contains(lower); }
		@Override public boolean tabHas(String lower) { return tab.toLowerCase().contains(lower); }
	}

	private static Branch branch(String command, Condition... conds) {
		Branch b = new Branch();
		for (Condition c : conds) {
			b.conditions.add(c);
		}
		b.action = new Action(ActType.COMMAND, command);
		return b;
	}

	private static Condition c(CondType t, String v) {
		return new Condition(t, false, v);
	}

	private static Condition not(CondType t, String v) {
		return new Condition(t, true, v);
	}

	/** The example from the guide: forge in the mines with a drill, else the hub. */
	private static HotkeyRule mines() {
		HotkeyRule r = new HotkeyRule("Warp");
		r.branches.add(branch("warp forge", c(CondType.ISLAND, "Dwarven Mines"), c(CondType.HOLDING, "drill")));
		r.branches.add(branch("/warp camp", c(CondType.ISLAND, "Dwarven Mines")));
		r.otherwise = new Action(ActType.COMMAND, "warp hub");
		return r;
	}

	@Test
	void firstMatchingIfWins() {
		Facts f = new Facts();
		f.island = "Dwarven Mines";
		f.held = "Titanium Drill DR-X555 TITANIUM_DRILL_2";
		assertEquals("warp forge", mines().pick(f).command());
		f.held = "Aspect of the End";
		assertEquals("warp camp", mines().pick(f).command());
		f.island = "Hub";
		assertEquals("warp hub", mines().pick(f).command());
	}

	@Test
	void islandIsExactButCaseFree() {
		Facts f = new Facts();
		f.island = "dwarven mines";
		assertEquals("warp camp", mines().pick(f).command());
		f.island = "Dwarven Mines 2";
		assertEquals("warp hub", mines().pick(f).command());
	}

	@Test
	void andOrAndNot() {
		HotkeyRule r = new HotkeyRule("x");
		Branch b = branch("a", c(CondType.SNEAKING, ""), c(CondType.IN_PARTY, ""));
		r.branches.add(b);
		Facts f = new Facts();
		f.sneaking = true;
		assertEquals(ActType.NOTHING, r.pick(f).type, "and needs both");
		b.any = true;
		assertEquals("a", r.pick(f).command(), "or needs one");
		r.branches.set(0, branch("b", not(CondType.SNEAKING, "")));
		assertEquals(ActType.NOTHING, r.pick(f).type, "not sneaking fails while sneaking");
		f.sneaking = false;
		assertEquals("b", r.pick(f).command());
	}

	@Test
	void menusOnlyRunMenuBranches() {
		HotkeyRule r = new HotkeyRule("x");
		r.branches.add(branch("normal"));
		r.branches.add(branch("in bazaar", c(CondType.MENU, "bazaar")));
		r.otherwise = new Action(ActType.COMMAND, "else");
		Facts f = new Facts();
		assertEquals("normal", r.pick(f).command());
		f.menu = "Bazaar ➜ Mining";
		assertEquals("in bazaar", r.pick(f).command());
		f.menu = "Wardrobe (1/2)";
		assertNull(r.pick(f), "no else inside other menus");
		assertTrue(r.worksInMenus());
		assertFalse(mines().worksInMenus());
		// "not in a menu called x" doesn't unlock menus
		HotkeyRule n = new HotkeyRule("n");
		n.branches.add(branch("y", not(CondType.MENU, "bazaar")));
		assertFalse(n.worksInMenus());
		assertNull(n.pick(f));
	}

	@Test
	void otherConditions() {
		Facts f = new Facts();
		assertTrue(c(CondType.ON_SKYBLOCK, "").test(f));
		assertTrue(c(CondType.AREA, "vill").test(f));
		assertTrue(c(CondType.AREA, "").test(f));
		assertFalse(c(CondType.HOLDING, "").test(f), "empty hand holds nothing");
		f.held = "Stick";
		assertTrue(c(CondType.HOLDING, "").test(f));
		assertFalse(c(CondType.KEY_HELD, "340").test(f));
		f.keys.add(340);
		assertTrue(c(CondType.KEY_HELD, "340").test(f));
		assertFalse(c(CondType.KEY_HELD, "junk").test(f));
		f.health = 30;
		assertTrue(c(CondType.HEALTH_BELOW, "50").test(f));
		assertFalse(c(CondType.HEALTH_BELOW, "20").test(f));
		f.sidebar = "Slay the boss!";
		assertTrue(c(CondType.SIDEBAR, "SLAY").test(f));
		f.tab = "Pests: 3";
		assertTrue(c(CondType.TAB, "pests").test(f));
		assertFalse(c(CondType.SLAYER, "").test(f));
	}

	@Test
	void disabledOrEmptyDoesNothing() {
		HotkeyRule r = mines();
		r.enabled = false;
		assertNull(r.pick(new Facts()));
		assertFalse(new Action(ActType.COMMAND, " / ").doesSomething());
		assertFalse(new Action(ActType.NOTHING, "x").doesSomething());
		assertEquals("pets", new Action(ActType.COMMAND, "//pets").command());
		assertEquals("/pets", new Action(ActType.COMMAND, "pets").describe());
	}

	@Test
	void jsonRoundTrip() {
		HotkeyRule r = mines();
		r.key = 71;
		r.branches.get(0).any = true;
		r.branches.get(1).conditions.add(not(CondType.SNEAKING, ""));
		HotkeyRule back = HotkeyRule.fromJson(r.toJson());
		assertEquals(r.toJson(), back.toJson());
		assertEquals(71, back.key);
		assertTrue(back.branches.get(0).any);
		assertTrue(back.branches.get(1).conditions.get(1).not);
		HotkeyRule copy = r.copy("Warp 2");
		assertEquals(HotkeyRule.NO_KEY, copy.key, "a copy has no key yet");
		assertEquals("Warp 2", copy.name);
	}

	@Test
	void badJsonNeverThrows() {
		assertEquals("Hotkey", HotkeyRule.fromJson(null).name);
		HotkeyRule r = HotkeyRule.fromJson(com.google.gson.JsonParser.parseString(
				"{\"name\":\"a\",\"key\":\"x\",\"branches\":[1,{\"if\":[{\"type\":\"FLY\"},{\"type\":\"sneaking\"}],\"do\":{\"type\":\"?\"}}],\"else\":7}"));
		assertEquals(HotkeyRule.NO_KEY, r.key);
		assertEquals(1, r.branches.size());
		assertEquals(1, r.branches.get(0).conditions.size());
		assertSame(ActType.NOTHING, r.branches.get(0).action.type);
		assertSame(ActType.NOTHING, r.otherwise.type);
	}

	@Test
	void cleanKeepsOneLine() {
		assertEquals("a b", HotkeyRule.clean("a\nb"));
		assertEquals(HotkeyRule.MAX_TEXT, HotkeyRule.clean("x".repeat(400)).length());
		Condition k = c(CondType.SNEAKING, "");
		k.setType(CondType.ISLAND);
		assertEquals("Hub", k.value);
	}
}

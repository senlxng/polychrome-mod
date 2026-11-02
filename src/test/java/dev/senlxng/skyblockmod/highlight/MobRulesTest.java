package dev.senlxng.skyblockmod.highlight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MobRulesTest {
	private final MobRules rules = new MobRules()
			.add("Ice Walker", 0)
			.addAll(1, "Lord Jawbus", "Golden Goblin")
			.add("  ", 2); // blank names are ignored

	@Test
	void matchesNameInsideTag() {
		boolean[] all = {true, true, true};
		assertEquals(0, rules.match("[lv45] ice walker 600/600❤", all));
		assertEquals(1, rules.match("[lv600] lord jawbus 100m/100m❤", all));
		assertEquals(-1, rules.match("[lv45] goblin 600/600❤", all));
		assertEquals(3, rules.size());
	}

	@Test
	void disabledGroupIsSkipped() {
		assertEquals(-1, rules.match("ice walker", new boolean[] {false, true}));
		assertEquals(1, rules.match("golden goblin", new boolean[] {false, true}));
	}

	@Test
	void removeGroup() {
		MobRules r = new MobRules().add("A", 0).add("B", 3).add("C", 3);
		r.removeGroup(3);
		assertEquals(1, r.size());
	}

	@Test
	void shortName() {
		assertEquals("Ice Walker", MobRules.shortName("[Lv45] Ice Walker 600/600❤"));
		assertEquals("Lord Jawbus", MobRules.shortName("[Lv600] Lord Jawbus 100M/100M❤"));
		assertEquals("Golden Goblin", MobRules.shortName("Golden Goblin 1.2k❤"));
	}
}

package dev.senlxng.skyblockmod.itemlist;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.3: item comparison rows. */
class CompareTest {
	@Test
	void rowsAndDifferences() {
		Compare.Item a = new Compare.Item("Sword A", -1, List.of("Damage: +100", "Strength: +50", "Crit Damage: +20%"), 1000, null);
		Compare.Item b = new Compare.Item("Sword B", -1, List.of("Damage: +120", "Crit Damage: +10%", "Intelligence: +30"), 5000, null);
		List<Compare.Row> rows = Compare.rows(a, b);
		assertEquals(4, rows.size());
		assertEquals("Dmg", rows.get(0).label());
		assertEquals(2, rows.get(0).better());
		assertEquals("+20", Compare.diff(rows.get(0).a(), rows.get(0).b()));
		assertEquals(1, rows.get(1).better(), "Str only on A");
		assertEquals("-50", Compare.diff(rows.get(1).a(), rows.get(1).b()));
		assertEquals("-10%", Compare.diff(rows.get(2).a(), rows.get(2).b()));
		assertEquals("", Compare.diff("+5", "+5"));
	}

	@Test
	void picks() {
		Compare.clear();
		Compare.Item a = new Compare.Item("A", -1, List.of(), Double.NaN, null);
		Compare.Item b = new Compare.Item("B", -1, List.of(), Double.NaN, null);
		Compare.add(a);
		assertFalse(Compare.ready());
		Compare.add(b);
		assertTrue(Compare.ready());
		Compare.add(a);
		assertFalse(Compare.ready(), "a third pick starts over");
		Compare.clear();
	}
}

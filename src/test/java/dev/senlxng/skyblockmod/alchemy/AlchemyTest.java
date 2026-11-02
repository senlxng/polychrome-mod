package dev.senlxng.skyblockmod.alchemy;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlchemyTest {
	@Test
	void durations() {
		assertEquals(86_400 + 2 * 3600 + 3 * 60 + 4, EffectText.duration("1d 2h 3m 4s"));
		assertEquals(3 * 86_400 + 4 * 3600, EffectText.duration("3 days, 4 hours"));
		assertEquals(12 * 60 + 34, EffectText.duration("12:34"));
		assertEquals(3600 + 2 * 60 + 3, EffectText.duration("1:02:03"));
		assertEquals(86_400 + 3600 + 60 + 1, EffectText.duration("1:01:01:01"));
		assertTrue(Double.isNaN(EffectText.duration("Speed V")));
		assertTrue(Double.isNaN(EffectText.duration("12 apples")));
	}

	@Test
	void footer() {
		Map<String, Double> out = new HashMap<>();
		EffectText.read(List.of("Active Effects", "You have 3 active effects. Use \"/effects\" to see them!",
				"God Potion: 1d 2h 3m", "Speed V 12:34", "", "Cookie Buff", "3d 4h 12m"), out);
		assertEquals(86_400 + 7200 + 180, out.get(EffectText.GOD_POTION));
		assertEquals(754, out.get("Speed V"));
		assertEquals(3 * 86_400 + 4 * 3600 + 12 * 60, out.get(EffectText.COOKIE));
		assertEquals(3, out.size());

		out.clear();
		EffectText.read(List.of("Cookie Buff", "Not active! Obtain booster cookies from the community shop in the hub."), out);
		assertEquals(0.0, out.get(EffectText.COOKIE));

		out.clear();
		EffectText.read(List.of("Cookie Buff: 2d 1h"), out); // one-line widget title
		assertEquals(2 * 86_400 + 3600, out.get(EffectText.COOKIE));
	}

	@Test
	void menuLore() {
		assertEquals(45 * 60, EffectText.menuRemaining(List.of("Grants +10 Speed", "", "Remaining: 45:00")));
		assertEquals(3600, EffectText.menuRemaining(List.of("Time Left: 1h")));
		assertTrue(Double.isNaN(EffectText.menuRemaining(List.of("Click to remove"))));
	}

	@Test
	void formatting() {
		assertEquals("3d 4h", EffectText.format(3 * 86_400 + 4 * 3600 + 59));
		assertEquals("4h 12m", EffectText.format(4 * 3600 + 12 * 60));
		assertEquals("12m 30s", EffectText.format(750));
		assertEquals("45s", EffectText.format(45));
		assertEquals(EffectText.COOKIE, EffectText.normalise("Booster Cookie Buff"));
		assertTrue(EffectText.important(EffectText.GOD_POTION));
	}

	@Test
	void brews() {
		BrewTimers t = new BrewTimers();
		t.observe(1, 64, -3, 20, 0);
		t.observe(1, 64, -3, 15, 5_000); // same stand, re-opened later: same end time
		assertEquals(1, t.all().size());
		BrewTimers.Brew b = t.find(BrewTimers.key(1, 64, -3));
		assertNotNull(b);
		assertEquals(20, b.totalSec);
		assertEquals(0.5, b.progress(10_000), 1e-9);
		List<BrewTimers.Brew> done = new ArrayList<>();
		t.tick(19_000, done);
		assertTrue(done.isEmpty());
		t.tick(20_000, done);
		assertEquals(1, done.size());
		done.clear();
		t.tick(30_000, done); // only once
		assertTrue(done.isEmpty());
		t.observe(1, 64, -3, 0, 40_000); // opened the finished stand: forgotten
		assertNull(t.find(BrewTimers.key(1, 64, -3)));
	}

	@Test
	void brewsSaveAndStopEarly() {
		BrewTimers t = new BrewTimers();
		t.observe(5, 70, 5, 30, 0);
		t.observe(-5, 70, 5, 30, 0);
		t.observe(5, 70, 5, 0, 2_000); // menu says it stopped: counts as finished now
		List<BrewTimers.Brew> done = new ArrayList<>();
		t.tick(2_000, done);
		assertEquals(1, done.size());
		BrewTimers copy = new BrewTimers();
		copy.fromJson(t.toJson());
		assertEquals(2, copy.all().size());
		assertFalse(copy.find(BrewTimers.key(-5, 70, 5)).done);
		assertTrue(BrewTimers.key(-5, 70, 5) != BrewTimers.key(5, 70, 5));
	}
}

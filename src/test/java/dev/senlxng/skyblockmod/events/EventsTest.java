package dev.senlxng.skyblockmod.events;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventsTest {
	@Test
	void calendar() {
		SkyblockCalendar.Date d = SkyblockCalendar.at(SkyblockCalendar.EPOCH_MS);
		assertEquals(new SkyblockCalendar.Date(1, 0, 1, 0, 0), d);
		assertEquals("Early Spring 1st, Year 1", d.toString());
		// One year + 2 months + 23 days + 6 hours later
		long t = SkyblockCalendar.EPOCH_MS + SkyblockCalendar.YEAR_MS + 2 * SkyblockCalendar.MONTH_MS
				+ 23 * SkyblockCalendar.DAY_MS + 6 * SkyblockCalendar.HOUR_MS;
		d = SkyblockCalendar.at(t);
		assertEquals(2, d.year());
		assertEquals("Late Spring", SkyblockCalendar.MONTHS[d.month()]);
		assertEquals(24, d.day());
		assertEquals(6, d.hour());
		assertEquals(t - 6 * SkyblockCalendar.HOUR_MS - 23 * SkyblockCalendar.DAY_MS, SkyblockCalendar.startOf(2, 2, 1));
		assertEquals("22nd", 22 + SkyblockCalendar.suffix(22));
		assertEquals("11th", 11 + SkyblockCalendar.suffix(11));
	}

	@Test
	void upcomingEvents() {
		// Autumn 29th: the Spooky Festival is running
		long spooky = SkyblockCalendar.startOf(300, 7, 29) + 1000;
		List<SkyblockCalendar.Upcoming> list = SkyblockCalendar.upcoming(spooky, 20);
		assertTrue(list.stream().anyMatch(u -> u.name().equals("Spooky Festival") && u.running()));
		assertTrue(list.size() <= 20);
		for (int i = 1; i < list.size(); i++) {
			assertTrue(Math.max(0, list.get(i - 1).startsIn()) <= Math.max(0, list.get(i).startsIn()));
		}
		// Dark Auction: at :55 of the real hour, 5 minutes long
		long hour = 1_700_000_000_000L - 1_700_000_000_000L % 3_600_000L;
		SkyblockCalendar.Upcoming da = SkyblockCalendar.hourly("Dark Auction", hour + 10 * 60_000L, 55, 5);
		assertEquals(45 * 60_000L, da.startsIn());
		da = SkyblockCalendar.hourly("Dark Auction", hour + 57 * 60_000L, 55, 5);
		assertTrue(da.running());
		da = SkyblockCalendar.hourly("Dark Auction", hour + 60 * 60_000L + 1, 55, 5);
		assertFalse(da.running());
	}

	@Test
	void rift() {
		assertEquals(12 * 60 + 34, EventText.riftLeft("ф Left: 12m 34s"));
		assertEquals(90, EventText.riftLeft("Time Left: 1m 30s"));
		assertEquals(45, EventText.riftLeft("ф 45s left"));
		assertTrue(Double.isNaN(EventText.riftLeft("Motes: 1,234")));
	}

	@Test
	void kuudra() {
		assertEquals(EventText.Kuudra.SUPPLIES, EventText.kuudra("[NPC] Elle: Okay adventurers, I will go and fish up Kuudra!"));
		assertEquals(EventText.Kuudra.FIGHT, EventText.kuudra("[NPC] Elle: Phew! The Ballista is finally ready! It should be strong enough to tank Kuudra's blows now!"));
		assertEquals(EventText.Kuudra.DONE, EventText.kuudra("KUUDRA DOWN!"));
		assertNull(EventText.kuudra("[NPC] Elle: Hello"));
		assertArrayEquals(new int[] {3, 6}, EventText.supplies("Steve recovered one of Elle's supplies! (3/6)"));
		assertNull(EventText.supplies("Steve picked up a supply"));
		assertEquals("T5", EventText.kuudraTier(" ⏣ Kuudra's Hollow (T5)"));
	}

	@Test
	void hoppity() {
		assertArrayEquals(new String[] {"Lunch", "appeared"}, EventText.egg("HOPPITY'S HUNT A Chocolate Lunch Egg has appeared!"));
		assertArrayEquals(new String[] {"Dinner", "found"}, EventText.egg("HOPPITY'S HUNT You found a Chocolate Dinner Egg near the well!"));
		assertNull(EventText.egg("You found a Chocolate Bar"));
		EggSpots e = new EggSpots();
		assertTrue(e.add("Hub", 10, 70, 10));
		assertFalse(e.add("Hub", 11, 70, 11)); // same spot
		assertTrue(e.add("The Park", 11, 70, 11));
		assertEquals(1, e.on("Hub").size());
		EggSpots copy = new EggSpots();
		copy.fromJson(e.toJson());
		assertEquals(2, copy.size());
	}

	@Test
	void election() {
		String json = "{\"success\":true,\"mayor\":{\"key\":\"fishing\",\"name\":\"Marina\",\"perks\":["
				+ "{\"name\":\"Fishing Festival\",\"description\":\"§7Start a fishing festival\",\"minister\":false},"
				+ "{\"name\":\"Luck of the Sea 2.0\",\"description\":\"Gain +15 Sea Creature Chance\"}],"
				+ "\"minister\":{\"key\":\"farming\",\"name\":\"Finnegan\",\"perk\":{\"name\":\"Pelt-pocalypse\",\"description\":\"x1.5 pelts\"}}}}";
		Election e = Election.parse(json);
		assertNotNull(e);
		assertEquals("Marina", e.mayor);
		assertEquals(2, e.perks.size());
		assertEquals("Start a fishing festival", e.perks.get(0).description());
		assertEquals("Marina (Fishing Festival, Luck of the Sea 2.0) · Minister Finnegan (Pelt-pocalypse)", e.summary());
		assertNull(Election.parse("{\"success\":false}"));
		assertNull(Election.parse("not json"));
	}

	@Test
	void diana() {
		// Trail from (0, 0) going +x, points along the way
		DianaGuess.Line a = DianaGuess.fit(List.of(new double[] {1, 70, 0}, new double[] {3, 70, 0.1},
				new double[] {5, 71, -0.1}, new double[] {7, 70, 0}), 0, 0);
		assertNotNull(a);
		assertEquals(1, a.dx(), 0.01);
		// Second trail from (50, -50) going +z towards (50, 0)
		DianaGuess.Line b = DianaGuess.fit(List.of(new double[] {50, 70, -49}, new double[] {50, 70, -45},
				new double[] {50, 70, -42}), 50, -50);
		DianaGuess g = DianaGuess.create();
		g.add(a);
		assertNull(g.guess());
		g.add(b);
		double[] p = g.guess();
		assertNotNull(p);
		assertEquals(50, p[0], 0.5);
		assertEquals(0, p[1], 0.5);
		// Parallel trails don't cross
		assertNull(DianaGuess.cross(new DianaGuess.Line(0, 0, 1, 0), new DianaGuess.Line(0, 10, 1, 0)));
		// Too few points
		assertNull(DianaGuess.fit(List.of(new double[] {1, 70, 0}), 0, 0));
	}
}

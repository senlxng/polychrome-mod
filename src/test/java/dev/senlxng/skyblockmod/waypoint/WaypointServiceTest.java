package dev.senlxng.skyblockmod.waypoint;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WaypointServiceTest {
	@AfterEach
	void clean() {
		WaypointService.clear();
	}

	@Test
	void replaceExpireAndRemoveBySource() {
		WaypointService.add(new Waypoint("Steve", "party", 0, 0, 0, 0, 1000));
		WaypointService.add(new Waypoint("steve", "party", 5, 0, 0, 0, 2000)); // same name + source: replaced
		WaypointService.add(new Waypoint("Pest", "pest", 1, 1, 1, 0, 0));
		assertEquals(2, WaypointService.all().size());
		assertEquals(5, WaypointService.all().get(0).x);
		WaypointService.tick(2000);
		assertEquals(1, WaypointService.all().size()); // the party one expired, the pest never does
		WaypointService.removeSource("pest");
		assertEquals(0, WaypointService.all().size());
	}

	@Test
	void oldestDropsWhenFull() {
		for (int i = 0; i < WaypointService.MAX + 5; i++) {
			WaypointService.add(new Waypoint("w" + i, "t", i, 0, 0, 0, 0));
		}
		assertEquals(WaypointService.MAX, WaypointService.all().size());
		assertEquals("w5", WaypointService.all().get(0).name);
	}

	@Test
	void replacingASourceKeepsSameNamesAndOtherSources() {
		WaypointService.clear();
		WaypointService.add(new Waypoint("Steve", "party", 0, 0, 0, 0, 0));
		Waypoint a = new Waypoint("Mob burrow", "diana", 1, 70, 1, 0, 0);
		Waypoint b = new Waypoint("Mob burrow", "diana", 9, 70, 9, 0, 0, false, true);
		WaypointService.replaceSource("diana", java.util.List.of(a, b));
		assertEquals(3, WaypointService.all().size());
		WaypointService.replaceSource("diana", java.util.List.of(b));
		assertEquals(2, WaypointService.all().size());
		int v = WaypointService.version();
		WaypointService.replaceSource("diana", java.util.List.of());
		assertEquals(1, WaypointService.all().size());
		org.junit.jupiter.api.Assertions.assertNotEquals(v, WaypointService.version());
		v = WaypointService.version();
		WaypointService.replaceSource("diana", java.util.List.of());
		assertEquals(v, WaypointService.version());
		WaypointService.clear();
	}
}

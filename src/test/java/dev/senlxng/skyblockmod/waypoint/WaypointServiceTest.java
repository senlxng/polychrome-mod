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
}

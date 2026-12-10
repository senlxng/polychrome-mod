package dev.senlxng.skyblockmod.profile;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfilePagesTest {
	private static final String PROFILES = """
			{"profiles":[{"profile_id":"p","cute_name":"Kiwi","selected":true,"members":{"abc":{
			 "collection":{"WHEAT":120,"MITHRIL_ORE":5000000,"LOG:2":7},
			 "player_data":{"crafted_generators":["WHEAT_1","WHEAT_3","WHEAT_2","WHEAT_3","COBBLESTONE_11","BAD"]},
			 "bestiary":{"kills":{"zombie_1":40,"last_killed_mob":"zombie_1","enderman_15":900}}
			}}}]}""";

	@Test
	void collectionsMinionsBestiary() {
		ProfileData d = ProfileData.parse("a", "abc", null, PROFILES, null);
		assertEquals(List.of("MITHRIL_ORE", "WHEAT", "LOG:2"), List.copyOf(d.collections.keySet()));
		assertEquals(3, d.minions.get("WHEAT"));
		assertEquals(11, d.minions.get("COBBLESTONE"));
		assertEquals(4, d.uniqueMinions); // WHEAT_1, _2, _3, COBBLESTONE_11 (duplicate and bad name not counted)
		assertEquals(List.of("enderman_15", "zombie_1"), List.copyOf(d.bestiary.keySet()));
		assertEquals(940, d.bestiaryTotal);
	}

	@Test
	void garden() {
		ProfileGarden g = ProfileGarden.parse("""
				{"success":true,"garden":{"garden_experience":10500,"unlocked_plots_ids":["a","b","c"],
				 "commission_data":{"total_completed":321,"unique_npcs_served":55},
				 "crop_upgrade_levels":{"WHEAT":9,"CARROT_ITEM":3},
				 "composter_data":{"upgrades":{"speed":25,"cost_reduction":5}}}}""");
		assertTrue(g.found);
		assertEquals(10, g.level);
		assertEquals(3, g.plots);
		assertEquals(321, g.visitorsServed);
		assertEquals(55, g.uniqueVisitors);
		assertEquals(9, g.cropUpgrades.get("WHEAT"));
		assertEquals(25, g.composter.get("speed"));
		assertFalse(ProfileGarden.parse(null).found);
		assertFalse(ProfileGarden.parse("{\"success\":true,\"garden\":null}").found);
		assertFalse(ProfileGarden.parse("not json").found);
		assertEquals(1, ProfileGarden.level(0));
		assertEquals(15, ProfileGarden.level(1e9));
	}
}

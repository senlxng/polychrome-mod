package dev.senlxng.skyblockmod.npc;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NpcTest {
	@Test
	void npcUuidsAreVersion2() {
		assertTrue(NpcNames.isNpcUuid(UUID.fromString("a1b2c3d4-0000-2000-8000-000000000000")));
		assertFalse(NpcNames.isNpcUuid(UUID.randomUUID())); // version 4 = real player
		assertFalse(NpcNames.isNpcUuid(null));
	}

	@Test
	void labels() {
		assertEquals("Banker", NpcNames.npcLabel("§eBanker"));
		assertEquals("Bazaar", NpcNames.npcLabel("§6Bazaar"));
		assertNull(NpcNames.npcLabel("§e§lCLICK"));
		assertNull(NpcNames.npcLabel("RIGHT CLICK"));
		assertNull(NpcNames.npcLabel("§8[§7Lv5§8] §cZombie §a100§f/§a100§c❤"));
		assertNull(NpcNames.npcLabel("[Lv 12] Spider"));
		assertNull(NpcNames.npcLabel(""));
		assertNull(NpcNames.npcLabel(null));
		assertNull(NpcNames.npcLabel("x"));
	}

	@Test
	void learnUpdatesOnlyWhenMoved() {
		NpcLocations l = new NpcLocations();
		assertTrue(l.learn("Banker", "Hub", 10, 70, 10));
		assertTrue(l.takeDirty());
		assertFalse(l.learn("Banker", "Hub", 10.5, 70, 10)); // same spot
		assertFalse(l.takeDirty());
		assertTrue(l.learn("Banker", "Hub", 20, 70, 10)); // moved
		assertEquals(20, l.find("banker", "hub").x);
		assertTrue(l.learn("Banker", "Garden", 0, 70, 0)); // same name, other island
		assertEquals(2, l.all().size());
		assertEquals(2, l.search("bank", "").size());
		assertEquals(1, l.search("bank", "Garden").size());
	}

	@Test
	void jsonRoundTripSkipsBadEntries() {
		NpcLocations l = new NpcLocations();
		l.add("Banker", "Hub", 1.23, 70, -5.67, true);
		l.learn("Bazaar", "Hub", 3, 70, 3);
		var json = l.toJson();
		json.add(com.google.gson.JsonParser.parseString("{\"name\":\"\",\"x\":1,\"y\":1,\"z\":1}"));
		json.add(com.google.gson.JsonParser.parseString("{\"name\":\"NoCoords\"}"));
		json.add(com.google.gson.JsonParser.parseString("42"));
		NpcLocations back = new NpcLocations();
		back.fromJson(json);
		assertEquals(2, back.all().size());
		NpcLocations.Entry banker = back.find("Banker", "Hub");
		assertNotNull(banker);
		assertTrue(banker.waypoint);
		assertEquals(1.2, banker.x, 1e-9);
		assertFalse(back.find("Bazaar", "Hub").waypoint);
		back.fromJson(null);
		assertTrue(back.all().isEmpty());
	}
}

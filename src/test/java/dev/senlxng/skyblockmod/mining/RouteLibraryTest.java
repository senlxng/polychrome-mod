package dev.senlxng.skyblockmod.mining;

import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.12: Mineshaft codes, the built-in route library, importing other mods' route codes. */
class RouteLibraryTest {
	/** Mining Cult's Glacite Tunnels Sapphire route, as shared (Skyblocker format). */
	private static final String SKYBLOCKER_SAPPHIRE = "removed";
	private static final String SKYTILS = "<Skytils-Waypoint-Data>(V1):H4sIAOucEGsC/12M3QrCMAxGX6Xkehts/oF3+gzeiUisQQuxGW1l1rF3N4WJILk4yfeRM4LFRDcJjiJszXEEjw/SDQ4Uk9ESKgMuMvprSW3IMSGf78IsQyzlgLkX59Pf/650L91aZVZ2yrdyoSSPF6ZiTOFJGlhhCXrW7VSZn2T/lSybzaxZzZp63XTTSecDHmamQ8MAAAA=";

	@Test
	void mineshaftCodes() {
		assertEquals("JADE_1", Mineshafts.code("12/02/26 m77CK JADE_1"));
		assertEquals("RUBY_C", Mineshafts.code("RUBY_C"));
		assertEquals("TUNG_1", Mineshafts.code(" TUNG_1 "));
		assertNull(Mineshafts.code("XXXX_1"));
		assertNull(Mineshafts.code("ABJADE_1"));
		assertNull(Mineshafts.code("Purse: 1,234"));
		assertEquals("Jade 1", Mineshafts.displayName("JADE_1"));
		assertEquals("Ruby Crystal", Mineshafts.displayName("RUBY_C"));
		assertEquals("Umber", Mineshafts.displayName("UMBE_1"));
		assertTrue(Mineshafts.fits("CRYSTAL", "ONYX_C"));
		assertFalse(Mineshafts.fits("CRYSTAL", "ONYX_1"));
		assertFalse(Mineshafts.fits("JADE_1", "JADE_2"));
		assertFalse(Mineshafts.fits("JADE_1", null));
	}

	@Test
	void builtInLibrary() throws Exception {
		String json;
		try (InputStream in = RouteLibraryTest.class.getResourceAsStream("/assets/polychrome/routes/library.json")) {
			assertNotNull(in);
			json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
		RouteLibrary lib = RouteLibrary.parse(json);
		assertEquals(22, lib.entries().size());
		MiningRoute jade = lib.forShaft("JADE_1");
		assertNotNull(jade);
		assertEquals("Jade 1", jade.name);
		assertEquals(71, jade.size());
		assertTrue(jade.fromLibrary());
		assertEquals("Crystal (any)", lib.forShaft("AQUA_C").name);
		assertNull(lib.forShaft("SAPP_1"));
		MiningRoute sap = lib.byId("glacite_tunnels_sapphire_gemstones").route();
		assertEquals("Dwarven Mines", sap.island);
		assertEquals("1-1 + Start", sap.label(0));
	}

	@Test
	void skyblockerCode() {
		RouteImport.Result r = RouteImport.read("  " + SKYBLOCKER_SAPPHIRE + "\n");
		assertTrue(r.ok(), r.problem());
		MiningRoute m = r.routes().get(0);
		assertEquals("glacite tunnels sapphire", m.name);
		assertEquals("Dwarven Mines", m.island);
		assertEquals(22, m.size());
		assertEquals(20, m.x(0));
		assertEquals(123, m.y(0));
		assertEquals("4-5 + End", m.label(21));
	}

	@Test
	void skytilsCode() {
		RouteImport.Result r = RouteImport.read(SKYTILS);
		assertTrue(r.ok(), r.problem());
		MiningRoute m = r.routes().get(0);
		assertEquals("Crystal Hollows", m.island);
		assertEquals(2, m.size());
		assertEquals(4, m.x(1));
		assertEquals(-7, m.z(1));
	}

	@Test
	void otherInputs() {
		assertFalse(RouteImport.read("WP:abc").ok());
		assertTrue(RouteImport.read("WP:abc").problem().contains("converter"));
		assertFalse(RouteImport.read("[Skyblocker-Waypoint-Data-V1]not base64!!").ok());
		assertFalse(RouteImport.read("").ok());
		RouteImport.Result plain = RouteImport.read("1 2 3\n4 5 6");
		assertEquals(2, plain.routes().get(0).size());
	}

	@Test
	void notesAndKindSurviveSaving() {
		MiningRoute r = new MiningRoute();
		r.add(1, 2, 3, "Start");
		r.add(4, 5, 6);
		r.area = "JADE_1";
		r.ordered = false;
		MiningRoute back = MiningRoute.fromJson(r.toJson());
		assertEquals("Start", back.label(0));
		assertNull(back.label(1));
		assertEquals("JADE_1", back.area);
		assertFalse(back.ordered);
		assertTrue(r.toggle(1, 2, 3) == false && r.size() == 1 && r.label(0) == null);
	}
}

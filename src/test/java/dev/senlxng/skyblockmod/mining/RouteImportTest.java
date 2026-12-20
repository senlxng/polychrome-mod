package dev.senlxng.skyblockmod.mining;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.12: Mineshaft codes, importing other mods' route codes. */
class RouteImportTest {
	/** A made-up route in Skyblocker's format: the prefix, then base64(gzip(JSON)). */
	private static String skyblockerSample() throws Exception {
		String json = "[{\"name\":\"test loop\",\"island\":\"mining_3\",\"waypoints\":["
				+ "{\"pos\":[1,100,2],\"name\":\"Start\"},{\"pos\":[5,101,-6],\"name\":\"End\"}]}]";
		ByteArrayOutputStream raw = new ByteArrayOutputStream();
		try (GZIPOutputStream gz = new GZIPOutputStream(raw)) {
			gz.write(json.getBytes(StandardCharsets.UTF_8));
		}
		return RouteImport.SKYBLOCKER + Base64.getEncoder().encodeToString(raw.toByteArray());
	}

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
	void skyblockerCode() throws Exception {
		RouteImport.Result r = RouteImport.read("  " + skyblockerSample() + "\n");
		assertTrue(r.ok(), r.problem());
		MiningRoute m = r.routes().get(0);
		assertEquals("test loop", m.name);
		assertEquals("Dwarven Mines", m.island);
		assertEquals(2, m.size());
		assertEquals(1, m.x(0));
		assertEquals(100, m.y(0));
		assertEquals("End", m.label(1));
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

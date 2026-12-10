package dev.senlxng.skyblockmod.mining;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MetalDetectorTest {
	private static final double TX = 512.5;
	private static final double TY = 60.5;
	private static final double TZ = 498.5;

	/** What the action bar would say standing at (x, y, z): rounded to 0.1 m. */
	private static double reading(double x, double y, double z) {
		return Math.round(Math.sqrt((x - TX) * (x - TX) + (y - TY) * (y - TY) + (z - TZ) * (z - TZ)) * 10) / 10.0;
	}

	private static void at(MetalDetector m, double x, double y, double z) {
		m.add(x, y, z, reading(x, y, z));
	}

	@Test
	void parsesActionBar() {
		assertEquals(12.3, MetalDetector.parse("  TREASURE: 12.3m   ❤ 100/100"), 1e-9);
		assertEquals(4, MetalDetector.parse("TREASURE: 4m"), 1e-9);
		assertTrue(Double.isNaN(MetalDetector.parse("1000/1000❤ 50 Defense")));
	}

	@Test
	void flatFloorGivesTwoHeightsThenAJumpPicksOne() {
		MetalDetector m = new MetalDetector();
		at(m, 500.3, 65, 490.2);
		assertEquals(MetalDetector.Status.MORE, m.result().status());
		at(m, 508.8, 65, 492.1);
		at(m, 503.1, 65, 505.7);
		at(m, 497.6, 65, 500.4);
		MetalDetector.Result r = m.result();
		assertEquals(MetalDetector.Status.TWO_HEIGHTS, r.status());
		assertEquals(TX, r.x(), 0.7);
		assertEquals(TZ, r.z(), 0.7);
		assertEquals(TY, r.y(), 0.8); // below first
		assertEquals(69.5, r.y2(), 0.8); // mirror above
		// Readings from higher up decide it
		at(m, 502.0, 67.2, 497.0);
		at(m, 506.0, 66.25, 495.0);
		r = m.result();
		assertEquals(MetalDetector.Status.FOUND, r.status());
		assertEquals(TX, r.x(), 0.7);
		assertEquals(TY, r.y(), 0.8);
		assertEquals(TZ, r.z(), 0.7);
	}

	@Test
	void sameSpotIsNotCountedTwiceAndLineIsNotEnough() {
		MetalDetector m = new MetalDetector();
		at(m, 500, 65, 490);
		at(m, 500.2, 65, 490.1);
		assertEquals(1, m.size());
		at(m, 505, 65, 490);
		at(m, 510, 65, 490);
		assertEquals(MetalDetector.Status.MORE, m.result().status()); // all on one line
	}

	@Test
	void newTreasureStartsOver() {
		MetalDetector m = new MetalDetector();
		at(m, 500.3, 65, 490.2);
		at(m, 508.8, 65, 492.1);
		at(m, 503.1, 65, 505.7);
		at(m, 497.6, 65, 500.4);
		assertTrue(m.result().status() != MetalDetector.Status.MORE);
		m.add(499, 65, 499, 40.0); // far off: the old treasure was dug
		assertEquals(1, m.size());
	}

	@Test
	void walkingAnLWithNoisyReadingsGuessesQuickly() {
		MetalDetector m = new MetalDetector();
		double[][] path = {{0, 0}, {2, 0}, {4, 0}, {4, 2}, {4, 4}, {3, 5}};
		double[] noise = {0.1, -0.2, 0.15, -0.1, 0.2, -0.15};
		for (int i = 0; i < path.length; i++) {
			double x = 500 + path[i][0];
			double z = 500 + path[i][1];
			m.add(x, 70, z, Math.round((reading(x, 70, z) + noise[i]) * 10) / 10.0);
		}
		MetalDetector.Result r = m.result();
		org.junit.jupiter.api.Assertions.assertNotEquals(MetalDetector.Status.MORE, r.status());
	}
}

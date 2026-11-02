package dev.senlxng.skyblockmod.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HealthRingTest {
	@Test
	void colours() {
		assertEquals(0xFF55FF55, HealthRing.color(1));
		assertEquals(0xFFFFFF55, HealthRing.color(0.5));
		assertEquals(0xFFFF5555, HealthRing.color(0));
		assertEquals(0xFFFF5555, HealthRing.color(-3)); // clamped
	}

	@Test
	void fractionAndEase() {
		assertEquals(0.5, HealthRing.fraction(50, 100));
		assertEquals(1, HealthRing.fraction(150, 100));
		assertEquals(0, HealthRing.fraction(Double.NaN, 100));
		assertEquals(0, HealthRing.fraction(10, 0));
		double v = HealthRing.ease(1, 0.5, 1.0 / 60);
		assertTrue(v < 1 && v > 0.5);
		assertEquals(0.5, HealthRing.ease(0.5004, 0.5, 0.016)); // snaps when close
	}

	@Test
	void gapIsBehindTheBoss() {
		// Camera at the origin, boss straight ahead on +x: the gap is centred on +x (behind)
		double start = HealthRing.start(0, 0, 10, 0);
		double gapCentre = start - (Math.PI * 2 - HealthRing.SWEEP) / 2;
		assertEquals(0, gapCentre, 1e-9);
		// The middle of the gauge faces the camera (-x)
		double middle = start + HealthRing.SWEEP / 2;
		assertEquals(-1, Math.cos(middle), 1e-9);
	}
}

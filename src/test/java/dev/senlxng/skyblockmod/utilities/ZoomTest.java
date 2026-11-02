package dev.senlxng.skyblockmod.utilities;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZoomTest {
	@Test
	void smoothEasingIsFrameRateIndependent() {
		// A quarter second at 60 FPS and at 240 FPS ends up in the same place
		double a = 1;
		for (int i = 0; i < 15; i++) {
			a = Zoom.step(a, 4, 1 / 60.0, true);
		}
		double b = 1;
		for (int i = 0; i < 60; i++) {
			b = Zoom.step(b, 4, 1 / 240.0, true);
		}
		assertEquals(a, b, 0.01);
		assertTrue(a > 3.9); // ~99% there after 0.25 s
		assertEquals(4, Zoom.step(3.9995, 4, 1 / 60.0, true)); // snaps when close
	}

	@Test
	void notSmoothJumps() {
		assertEquals(4, Zoom.step(1, 4, 0.001, false));
		assertEquals(1, Zoom.step(4, 1, 0.001, false));
	}

	@Test
	void zoomStaysInRange() {
		assertEquals(Zoom.MIN_ZOOM, Zoom.clampZoom(0.5));
		assertEquals(Zoom.MAX_ZOOM, Zoom.clampZoom(500));
		assertEquals(7, Zoom.clampZoom(7));
	}
}

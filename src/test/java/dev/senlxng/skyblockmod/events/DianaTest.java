package dev.senlxng.skyblockmod.events;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.11: trail guess, particle kinds, burrow list, event chat. */
class DianaTest {
	private static final double[] FROM = {10.3, 72.6, -40.7};
	private static final DianaParticles.Kind SPARKLE = DianaParticles.Kind.SPARKLE;

	/** Points of a trail: first control point 4 blocks along the view + 3 up, {@code total} steps in all. */
	private static double[][] trail(double[] end, double yaw, double pitch, int points, int total) {
		double cos = Math.cos(Math.toRadians(pitch));
		double[] p1 = {FROM[0] - Math.sin(Math.toRadians(yaw)) * cos * 4,
				FROM[1] - Math.sin(Math.toRadians(pitch)) * 4 + 3, FROM[2] + Math.cos(Math.toRadians(yaw)) * cos * 4};
		double[] p2 = {end[0] - 8, end[1] + 12, end[2] + 5};
		double[][] out = new double[points][3];
		for (int i = 0; i < points; i++) {
			double t = i / (double) total;
			for (int k = 0; k < 3; k++) {
				out[i][k] = Math.pow(1 - t, 3) * FROM[k] + 3 * (1 - t) * (1 - t) * t * p1[k]
						+ 3 * (1 - t) * t * t * p2[k] + t * t * t * end[k];
			}
		}
		return out;
	}

	private static boolean add(DianaGuess g, double[] p) {
		return g.add(p[0], p[1], p[2], FROM[0], FROM[1], FROM[2]);
	}

	private static DianaGuess of(double[][] points) {
		DianaGuess g = new DianaGuess();
		for (double[] p : points) {
			add(g, p);
		}
		return g;
	}

	private static void near(double[] want, double[] got, double tolerance) {
		assertNotNull(got);
		for (int i = 0; i < 3; i++) {
			assertEquals(want[i], got[i], tolerance);
		}
	}

	// ------------------------------------------------------------------ guess

	@Test
	void controlPointDistance() {
		assertEquals(Math.sqrt(7), DianaGuess.controlDistance(0), 1e-9);
		assertEquals(4.54138, DianaGuess.controlDistance(0.5), 1e-4);
		assertEquals(1.54138, DianaGuess.controlDistance(-0.5), 1e-4);
	}

	@Test
	void findsTheEndFromTheFirstPartWhereverYouLook() {
		double[] end = {95.5, 69, 60.5};
		for (double yaw : new double[] {-170, -60, 0, 45, 120}) {
			for (double pitch : new double[] {-60, -10, 0, 30, 70}) {
				near(end, of(trail(end, yaw, pitch, 20, 80)).steady(), 0.05);
			}
		}
		near(new double[] {-180.5, 90, 150.5}, of(trail(new double[] {-180.5, 90, 150.5}, 20, 5, 40, 160)).steady(), 0.1);
	}

	@Test
	void repeatedParticlesDontMoveTheGuess() {
		double[] end = {60.5, 70, -90.5};
		double[][] t = trail(end, 30, 10, 20, 70);
		DianaGuess g = new DianaGuess();
		for (int i = 0; i < t.length; i++) {
			assertTrue(add(g, t[i]));
			assertFalse(add(g, t[i])); // A A
			if (i > 0) {
				assertFalse(add(g, t[i - 1])); // A B A B
			}
		}
		assertEquals(20, g.count());
		near(end, g.steady(), 0.05);
	}

	@Test
	void particlesOfOtherTrailsAreLeftOut() {
		double[] end = {60.5, 70, -90.5};
		double[][] t = trail(end, 30, 10, 20, 70);
		DianaGuess g = new DianaGuess();
		assertFalse(add(g, new double[] {FROM[0] + 20, FROM[1], FROM[2]})); // doesn't start at you
		assertFalse(add(g, new double[] {Double.NaN, 70, 0}));
		for (double[] p : t) {
			add(g, p);
			assertFalse(add(g, new double[] {p[0] + 10, p[1], p[2]})); // too far from the last one
		}
		near(end, g.steady(), 0.05);
	}

	@Test
	void oneStrayParticleIsSkipped() {
		double[] end = {60.5, 70, -90.5};
		double[][] t = trail(end, 30, 10, 24, 70);
		DianaGuess g = new DianaGuess();
		for (int i = 0; i < t.length; i++) {
			add(g, t[i]);
			if (i == 11) {
				assertTrue(add(g, new double[] {t[i][0] + 0.6, t[i][1] + 0.8, t[i][2]}));
			}
		}
		near(end, g.solve(), 0.1);
	}

	@Test
	void tinyNoiseMovesItOnlyALittle() {
		double[] end = {60.5, 70, -70.5};
		Random r = new Random(7);
		for (int run = 0; run < 20; run++) {
			double[][] t = trail(end, 30, 10, 40, 60);
			for (double[] p : t) {
				for (int k = 0; k < 3; k++) {
					p[k] += (r.nextDouble() - 0.5) * 0.002;
				}
			}
			near(end, of(t).steady(), 2);
		}
	}

	@Test
	void tooShortOrNotATrailMeansNoGuess() {
		double[][] t = trail(new double[] {60.5, 70, -90.5}, 30, 10, 20, 70);
		assertNull(of(new double[0][]).solve());
		assertNull(of(java.util.Arrays.copyOf(t, 5)).solve());
		assertNull(of(java.util.Arrays.copyOf(t, 6)).steady()); // one more needed to compare
		Random r = new Random(3);
		for (int run = 0; run < 50; run++) {
			double[][] mess = new double[20][3];
			for (double[] p : mess) {
				for (int k = 0; k < 3; k++) {
					p[k] = FROM[k] + r.nextDouble() * 1.5;
				}
			}
			assertNull(of(mess).steady());
		}
		// A curve that ends deep underground
		assertNull(of(trail(new double[] {60.5, -300, -90.5}, 30, 10, 20, 70)).steady());
		DianaGuess g = of(t);
		g.clear();
		assertEquals(0, g.count());
		assertNull(g.steady());
	}

	// ------------------------------------------------------------------ particles

	@Test
	void particleKinds() {
		assertEquals(DianaParticles.Kind.TRAIL, kind(DianaParticles.Type.DRIPPING_LAVA, 2, -0.5f, 0, 0));
		assertEquals(DianaParticles.Kind.TREASURE, kind(DianaParticles.Type.DRIPPING_LAVA, 2, 0.01f, 0.35f, 0.1f));
		assertEquals(DianaParticles.Kind.START, kind(DianaParticles.Type.ENCHANTED_HIT, 4, 0.01f, 0.5f, 0.1f));
		assertEquals(DianaParticles.Kind.MOB, kind(DianaParticles.Type.CRIT, 3, 0.01f, 0.5f, 0.1f));
		assertEquals(SPARKLE, kind(DianaParticles.Type.ENCHANT, 5, 0.05f, 0.5f, 0.4f));
		// Normal crits, lava drips and others
		assertEquals(DianaParticles.Kind.NONE, kind(DianaParticles.Type.CRIT, 1, 0.01f, 0.5f, 0.1f));
		assertEquals(DianaParticles.Kind.NONE, kind(DianaParticles.Type.CRIT, 3, 0.2f, 0.5f, 0.1f));
		assertEquals(DianaParticles.Kind.NONE, kind(DianaParticles.Type.DRIPPING_LAVA, 1, 0, 0, 0));
		assertEquals(DianaParticles.Kind.NONE, kind(DianaParticles.Type.OTHER, 3, 0.01f, 0.5f, 0.1f));
	}

	private static DianaParticles.Kind kind(DianaParticles.Type t, int count, float speed, float side, float up) {
		return DianaParticles.classify(t, count, speed, side, up, side);
	}

	// ------------------------------------------------------------------ burrows

	private static void confirm(DianaBurrows b, DianaParticles.Kind kind, int x, int z, long now) {
		b.seen(SPARKLE, x, 70, z, now);
		b.seen(kind, x, 70, z, now);
		b.seen(kind, x, 70, z, now);
	}

	@Test
	void aBurrowNeedsBothKindsOfParticles() {
		DianaBurrows b = new DianaBurrows();
		assertFalse(b.seen(DianaParticles.Kind.MOB, 0, 70, 0, 1000));
		assertFalse(b.seen(DianaParticles.Kind.MOB, 0, 70, 0, 1100));
		assertEquals(0, b.confirmedCount()); // crits alone
		assertTrue(b.seen(SPARKLE, 0, 70, 0, 1200));
		assertEquals(DianaBurrows.Type.MOB, b.nearest(0, 0).type);
		// One stray particle of another type changes nothing, two do
		b.seen(DianaParticles.Kind.TREASURE, 0, 70, 0, 1300);
		assertEquals(DianaBurrows.Type.MOB, b.nearest(0, 0).type);
		b.seen(DianaParticles.Kind.TREASURE, 0, 70, 0, 1400);
		assertEquals(DianaBurrows.Type.TREASURE, b.nearest(0, 0).type);
		// Sparkles alone or too long before: not a burrow, and forgotten soon
		DianaBurrows c = new DianaBurrows();
		c.seen(SPARKLE, 5, 70, 5, 1000);
		c.seen(DianaParticles.Kind.START, 5, 70, 5, 9000);
		c.seen(DianaParticles.Kind.START, 5, 70, 5, 9100);
		assertEquals(0, c.confirmedCount());
		c.tick(0, 70, 0, true, 20_000);
		assertTrue(c.all().isEmpty());
	}

	@Test
	void diggingRemovesItAndLateParticlesDontBringItBack() {
		DianaBurrows b = new DianaBurrows();
		confirm(b, DianaParticles.Kind.START, 10, 10, 1000);
		confirm(b, DianaParticles.Kind.MOB, 14, 10, 1000);
		int v = b.version();
		b.dug(10, 70, 10, true, 2000);
		assertTrue(b.version() > v);
		assertEquals(1, b.confirmedCount());
		assertEquals(14, b.nearest(10, 10).x);
		confirm(b, DianaParticles.Kind.START, 10, 10, 3000);
		assertEquals(1, b.confirmedCount());
		confirm(b, DianaParticles.Kind.START, 10, 10, 3000 + DianaBurrows.DUG_QUIET_MS);
		assertEquals(2, b.confirmedCount());
		// Exact block: one 4 blocks further isn't taken. Only your position: the nearest is
		b.dug(18, 70, 10, true, 30_000);
		assertEquals(2, b.confirmedCount());
		b.dug(16, 70, 10, false, 30_000);
		assertEquals(1, b.confirmedCount());
		assertEquals(10, b.nearest(0, 0).x);
	}

	@Test
	void guessIsReplacedConfirmedDugOrDropped() {
		DianaBurrows b = new DianaBurrows();
		assertEquals(DianaBurrows.GuessResult.NEW, b.guess(100, 70, 100, 1000));
		assertEquals(DianaBurrows.GuessResult.MOVED, b.guess(101, 70, 100, 1100));
		assertEquals(101, b.guessX());
		assertEquals(DianaBurrows.GuessResult.NEW, b.guess(200, 70, 100, 1200)); // only one guess at a time
		// Confirmed nearby: the burrow takes over, and guessing it again isn't needed
		confirm(b, DianaParticles.Kind.MOB, 203, 102, 2000);
		assertFalse(b.hasGuess());
		assertEquals(DianaBurrows.GuessResult.KNOWN, b.guess(203, 70, 101, 2100));
		assertFalse(b.hasGuess());
		// A dig far away keeps it, one close by drops it
		b.guess(300, 70, 300, 3000);
		b.dug(203, 70, 102, true, 3100);
		assertTrue(b.hasGuess());
		b.dug(310, 70, 300, true, 3200);
		assertFalse(b.hasGuess());
		// Standing on it with the spade out and nothing there
		b.guess(50, 70, 50, 4000);
		assertFalse(b.tick(50, 71, 50, true, 5000));
		assertFalse(b.tick(50, 71, 50, false, 8000)); // spade put away: starts over
		assertFalse(b.tick(50, 71, 50, true, 9000));
		assertFalse(b.tick(50, 71, 50, true, 13_000));
		assertTrue(b.tick(50, 71, 50, true, 14_000));
		assertFalse(b.hasGuess());
		// Too old
		b.guess(50, 70, 50, 20_000);
		assertFalse(b.tick(0, 70, 0, false, 20_001 + DianaBurrows.GUESS_MS));
		assertFalse(b.hasGuess());
	}

	@Test
	void goneBurrowsAndClearing() {
		DianaBurrows b = new DianaBurrows();
		confirm(b, DianaParticles.Kind.TREASURE, 10, 10, 1000);
		b.tick(100, 70, 100, true, 60_000); // far away: we can't tell
		b.tick(10, 71, 10, false, 70_000); // no spade in hand: no particles anyway
		assertEquals(1, b.confirmedCount());
		b.tick(10, 71, 10, true, 80_000);
		b.seen(SPARKLE, 10, 70, 10, 82_000); // still there
		b.tick(10, 71, 10, true, 85_500);
		assertEquals(1, b.confirmedCount());
		b.tick(10, 71, 10, true, 85_500 + DianaBurrows.GONE_MS);
		assertEquals(0, b.confirmedCount());

		confirm(b, DianaParticles.Kind.TREASURE, 10, 10, 100_000);
		b.guess(90, 70, 90, 100_000);
		b.dug(50, 70, 50, true, 100_000);
		int v = b.version();
		b.clear();
		assertTrue(b.version() > v);
		assertTrue(b.all().isEmpty());
		assertFalse(b.hasGuess());
		confirm(b, DianaParticles.Kind.MOB, 50, 50, 100_100); // another lobby: may be there
		assertEquals(1, b.confirmedCount());
		// Never grows without limit; confirmed ones stay when there are unconfirmed ones to drop
		for (int i = 0; i < 100; i++) {
			b.seen(SPARKLE, 1000 + i, 70, 0, 100_200 + i);
		}
		assertEquals(DianaBurrows.MAX, b.all().size());
		assertEquals(1, b.confirmedCount());
	}

	// ------------------------------------------------------------------ event

	@Test
	void eventChatAndState() {
		DianaEvent e = new DianaEvent();
		assertFalse(e.active(null, 1000)); // not known = no
		assertEquals(DianaEvent.Line.NONE, e.onChat("Guild > Bob: You dug out a Griffin Burrow! (1/4)", 1000));
		assertEquals(DianaEvent.Line.NONE, e.onChat("You dug out a Griffin Burrow! nice", 1000));
		assertEquals(DianaEvent.Line.NONE, e.onChat(null, 1000));
		assertFalse(e.active(null, 1000));
		assertEquals(DianaEvent.Line.BURROW_DUG, e.onChat("You dug out a Griffin Burrow! (2/10)", 1000));
		assertEquals(2, e.chain());
		assertEquals(10, e.chainLength());
		assertTrue(e.active(null, 2000));
		assertFalse(e.active(null, 1000 + DianaEvent.PROOF_MS));
		assertEquals(DianaEvent.Line.BURROW_DUG, e.onChat("You finished the Griffin burrow chain! (4/4)", 3000));
		e.newLobby();
		assertEquals(0, e.chainLength());
		assertTrue(e.active(null, 4000));

		Election diana = new Election("Diana", List.of(new Election.Perk("Mythological Ritual", "")), null, null);
		Election minister = new Election("Cole", List.of(), "Diana", new Election.Perk("Mythological Ritual", ""));
		Election other = new Election("Diana", List.of(new Election.Perk("Pet XP Buff", "")), null, null);
		long later = 10_000_000;
		assertTrue(e.active(diana, later));
		assertTrue(e.active(minister, later));
		assertFalse(e.active(other, later));
		assertEquals(DianaEvent.Line.EVENT_OFF, e.onChat("The mythological ritual isn't active!", later));
		assertFalse(e.active(diana, later)); // Hypixel's own word counts more
	}
}

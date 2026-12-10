package dev.senlxng.skyblockmod.mining;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.22: Scatha mining worm cooldown and Worm / Scatha from the name tag. */
class WormWatchTest {
	@Test
	void namesTags() {
		assertEquals(WormWatch.Kind.WORM, WormWatch.kind("[Lv5] Worm 5,000/5,000❤"));
		assertEquals(WormWatch.Kind.SCATHA, WormWatch.kind("[Lv10] Scatha 10k/10k❤"));
		assertNull(WormWatch.kind("[Lv50] Flaming Worm 1k❤"), "a different mob");
		assertNull(WormWatch.kind("[Lv60] Bal"));
		assertTrue(WormWatch.isSpawnLine("You hear the sound of something approaching... "));
		assertFalse(WormWatch.isSpawnLine("Worm spawned! (25 this session)"));
	}

	@Test
	void cooldownAndLastWorm() {
		WormWatch w = new WormWatch();
		assertEquals(-1, w.remaining(0), "nothing seen yet");
		w.spawned(1000);
		assertEquals(30_000, w.remaining(1000));
		assertEquals(18_000, w.remaining(13_000));
		assertEquals(-1, w.readyFor(13_000));
		assertEquals(0.4f, w.progress(13_000), 1e-4);
		assertTrue(w.identified(WormWatch.Kind.SCATHA));
		assertFalse(w.identified(WormWatch.Kind.WORM), "only the first tag counts");
		assertEquals(WormWatch.Kind.SCATHA, w.last());
		assertEquals(0, w.remaining(40_000));
		assertEquals(9_000, w.readyFor(40_000));
		w.spawned(50_000);
		assertTrue(w.pending(52_000));
		assertFalse(w.pending(56_000), "no tag within 5 s: stays unknown");
		assertFalse(w.identified(WormWatch.Kind.WORM));
		assertEquals(2, w.worms());
		assertEquals(1, w.scathas());
		w.newLobby();
		assertEquals(-1, w.remaining(60_000));
		assertEquals(2, w.worms(), "counts stay for the session");
	}
}

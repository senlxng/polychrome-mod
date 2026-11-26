package dev.senlxng.skyblockmod.utilities;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EtherwarpTest {
	/** A fake world: listed blocks are solid, everything else is air. */
	private static final class Fake implements Etherwarp.World {
		final Set<Long> solid = new HashSet<>();

		Fake add(int x, int y, int z) {
			solid.add(key(x, y, z));
			return this;
		}

		static long key(int x, int y, int z) {
			return ((long) x & 0xFFFFF) << 40 | ((long) y & 0xFFFFF) << 20 | ((long) z & 0xFFFFF);
		}

		@Override
		public boolean passable(int x, int y, int z) {
			return !solid.contains(key(x, y, z));
		}
	}

	private final Etherwarp.Hit hit = new Etherwarp.Hit();

	@Test
	void items() {
		assertTrue(Etherwarp.isEtherItem("ASPECT_OF_THE_VOID", 1, null));
		assertTrue(Etherwarp.isEtherItem("ASPECT_OF_THE_END", 1, null));
		assertTrue(Etherwarp.isEtherItem("ETHERWARP_CONDUIT", 0, null));
		assertFalse(Etherwarp.isEtherItem("ASPECT_OF_THE_VOID", 0, null)); // not merged
		assertFalse(Etherwarp.isEtherItem("HYPERION", 1, null));
		assertTrue(Etherwarp.isEtherItem("", 0, List.of("Ability: Ether Transmission  SNEAK RIGHT CLICK")));
	}

	@Test
	void ranges() {
		assertEquals(57, Etherwarp.range(true, 0, null));
		assertEquals(61, Etherwarp.range(true, 4, null));
		assertEquals(61, Etherwarp.range(true, 9, null)); // clamped
		assertEquals(57, Etherwarp.range(true, -3, null));
		assertEquals(59, Etherwarp.range(false, 0, List.of("Teleport to your targeted block up to 59 blocks away.")));
		assertEquals(57, Etherwarp.range(false, 0, List.of("up to 12 blocks"))); // not an etherwarp range
		assertEquals(57, Etherwarp.range(false, 0, null));
	}

	@Test
	void landsOnTheFloorAhead() {
		// Floor at y = 63 from x = 5..15; eye at (0.5, 65.62, 0.5) looking down-forward
		Fake w = new Fake();
		for (int x = 5; x <= 15; x++) {
			w.add(x, 63, 0);
		}
		Etherwarp.cast(0.5, 65.62, 0.5, 1, -0.3, 0, 57, w, hit);
		assertEquals(Etherwarp.Status.VALID, hit.status);
		assertEquals(63, hit.y);
		assertTrue(hit.x >= 5 && hit.x <= 15);
		assertEquals(0, hit.z);
	}

	@Test
	void ceilingRightAboveBlocksIt() {
		Fake w = new Fake().add(10, 63, 0).add(10, 65, 0); // block, air, block: only 1 block of room
		Etherwarp.cast(0.5, 63.5, 0.5, 1, 0, 0, 57, w, hit); // straight at the block at y 63
		assertEquals(Etherwarp.Status.BLOCKED, hit.status);
		assertEquals(10, hit.x);
		Fake open = new Fake().add(10, 63, 0).add(10, 66, 0); // two blocks of room: fine
		Etherwarp.cast(0.5, 63.5, 0.5, 1, 0, 0, 57, open, hit);
		assertEquals(Etherwarp.Status.VALID, hit.status);
	}

	@Test
	void rangeAndNothing() {
		Fake w = new Fake().add(60, 64, 0);
		Etherwarp.cast(0.5, 64.5, 0.5, 1, 0, 0, 57, w, hit);
		assertEquals(Etherwarp.Status.NONE, hit.status); // 59.5 blocks away, range 57
		Etherwarp.cast(0.5, 64.5, 0.5, 1, 0, 0, 61, w, hit);
		assertEquals(Etherwarp.Status.VALID, hit.status); // tuned to 61
		Etherwarp.cast(0.5, 64.5, 0.5, 0, 1, 0, 57, new Fake(), hit);
		assertEquals(Etherwarp.Status.NONE, hit.status); // sky
		Etherwarp.cast(0.5, 64.5, 0.5, 0, 0, 0, 57, w, hit);
		assertEquals(Etherwarp.Status.NONE, hit.status); // no direction
	}

	@Test
	void diagonalRayDoesNotSkipCorners() {
		// A single block on the exact diagonal is hit, not jumped over
		Fake w = new Fake().add(5, 64, 5);
		Etherwarp.cast(0.5, 64.5, 0.5, 1, 0, 1, 57, w, hit);
		assertEquals(Etherwarp.Status.VALID, hit.status);
		assertEquals(5, hit.x);
		assertEquals(5, hit.z);
	}
}

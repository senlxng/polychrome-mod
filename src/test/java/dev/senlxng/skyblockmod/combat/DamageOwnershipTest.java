package dev.senlxng.skyblockmod.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DamageOwnershipTest {
	@Test
	void nothingDoneMeansNothingIsMine() {
		DamageOwnership o = new DamageOwnership();
		assertFalse(o.isMine(1000, 0, 64, 0));
	}

	@Test
	void meleeHitCountsNearTheMobShortlyAfter() {
		DamageOwnership o = new DamageOwnership();
		o.recordHit(10_000, 100, 64, 100);
		// The tag pops up a little above and beside the mob
		assertTrue(o.isMine(10_050, 100.6, 65.5, 99.4));
		// Same tick, read just before the hit was recorded
		assertTrue(o.isMine(9_950, 100, 65, 100));
		// Cleave on the mob next to it
		assertTrue(o.isMine(10_200, 103, 64, 102));
	}

	@Test
	void otherPlayersHitsElsewhereAreNotMine() {
		DamageOwnership o = new DamageOwnership();
		o.recordHit(10_000, 100, 64, 100);
		// Someone else fighting a mob 8 blocks away at the same moment
		assertFalse(o.isMine(10_050, 108, 64, 100));
		// Someone else hitting "my" mob long after my last hit
		assertFalse(o.isMine(11_500, 100, 65, 100));
	}

	@Test
	void abilityCoversAWiderAreaAroundMe() {
		DamageOwnership o = new DamageOwnership();
		o.recordAbility(5_000, 0, 70, 0);
		assertTrue(o.isMine(5_300, 9, 70, 5)); // Hyperion-style blast, ~10 blocks away
		assertTrue(o.isMine(6_900, 2, 71, 2));
		assertFalse(o.isMine(5_300, 20, 70, 0)); // too far
		assertFalse(o.isMine(7_500, 2, 70, 2)); // too late
	}

	@Test
	void projectileCountsWhereItWasLastSeen() {
		DamageOwnership o = new DamageOwnership();
		o.trackProjectile(42, 1_000, 10, 65, 0);
		o.trackProjectile(42, 1_100, 20, 65, 0); // flew on; only the newest spot counts
		assertTrue(o.isMine(1_400, 21, 66, 1)); // hit and vanished, tag where it landed
		assertFalse(o.isMine(1_400, 10, 65, 0)); // its old spot is gone
		assertFalse(o.isMine(2_300, 21, 66, 1)); // long after
	}

	@Test
	void manyProjectilesReuseTheOldestSlot() {
		DamageOwnership o = new DamageOwnership();
		for (int i = 0; i < 40; i++) {
			o.trackProjectile(i, 1_000 + i, i * 10, 64, 0);
		}
		assertTrue(o.isMine(1_100, 390, 64, 0)); // the newest is kept
		assertFalse(o.isMine(1_100, 0, 64, 0)); // the oldest was replaced
	}

	@Test
	void clearForgetsEverything() {
		DamageOwnership o = new DamageOwnership();
		o.recordHit(1_000, 0, 64, 0);
		o.trackProjectile(1, 1_000, 5, 64, 0);
		o.clear();
		assertFalse(o.isMine(1_050, 0, 64, 0));
		assertFalse(o.isMine(1_050, 5, 64, 0));
	}
}

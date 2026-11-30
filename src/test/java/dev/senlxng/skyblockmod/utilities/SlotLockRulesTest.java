package dev.senlxng.skyblockmod.utilities;

import org.junit.jupiter.api.Test;

import static dev.senlxng.skyblockmod.utilities.SlotLockRules.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlotLockRulesTest {
	@Test
	void toggleAndRange() {
		long m = toggle(0, 5);
		assertTrue(isLocked(m, 5));
		assertFalse(isLocked(m, 4));
		assertEquals(0, toggle(m, 5));
		assertEquals(0, toggle(0, 41), "slot 41 doesn't exist");
		assertEquals(0, toggle(0, -1));
		assertTrue(isLocked(toggle(0, 40), 40), "off-hand");
		assertEquals(0, clean(1L << 50));
	}

	@Test
	void nothingLockedBlocksNothing() {
		assertFalse(blocksClick(0, true, 3, THROW, 1));
	}

	@Test
	void lockedSlotCantBeDroppedMovedOrTaken() {
		long m = toggle(0, 7);
		assertTrue(blocksClick(m, true, 7, THROW, 0), "Q");
		assertTrue(blocksClick(m, true, 7, THROW, 1), "Ctrl+Q");
		assertTrue(blocksClick(m, true, 7, PICKUP, 0), "click");
		assertTrue(blocksClick(m, true, 7, PICKUP, 1), "right click");
		assertTrue(blocksClick(m, true, 7, QUICK_MOVE, 0), "shift click");
		assertTrue(blocksClick(m, true, 7, SWAP, 2), "number key on the locked slot");
	}

	@Test
	void otherSlotsStayFree() {
		long m = toggle(0, 7);
		assertFalse(blocksClick(m, true, 8, THROW, 0));
		assertFalse(blocksClick(m, true, 8, PICKUP, 0));
		assertFalse(blocksClick(m, true, 8, SWAP, 2));
		assertFalse(blocksClick(m, false, 7, THROW, 0), "slot 7 of a chest is not inventory slot 7");
		assertFalse(blocksClick(m, false, -1, PICKUP, 0), "clicking outside the window with a held item");
	}

	@Test
	void numberKeySwapWithLockedHotbarSlotIsBlocked() {
		long m = toggle(0, 2);
		assertTrue(blocksClick(m, false, 13, SWAP, 2), "chest slot swapped with locked hotbar 3");
		assertTrue(blocksClick(m, true, 20, SWAP, 2), "backpack slot swapped with locked hotbar 3");
		assertFalse(blocksClick(m, true, 20, SWAP, 3));
		assertTrue(blocksClick(toggle(0, 40), true, 20, SWAP, 40), "off-hand swap");
	}

	@Test
	void dropKeyIsBlockedOnlyForTheLockedHeldSlot() {
		long m = toggle(0, 3);
		assertTrue(SlotLockRules.blocksDrop(m, 3), "Q on the locked held slot");
		assertFalse(SlotLockRules.blocksDrop(m, 4));
		assertFalse(SlotLockRules.blocksDrop(0, 3), "nothing locked");
	}

	@Test
	void draggingAndCloningAreLeftAlone() {
		long m = toggle(0, 7);
		assertFalse(blocksClick(m, true, 7, QUICK_CRAFT, 0));
		assertFalse(blocksClick(m, true, 7, CLONE, 2));
	}
}

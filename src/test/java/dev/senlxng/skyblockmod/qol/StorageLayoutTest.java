package dev.senlxng.skyblockmod.qol;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.17: storage pages side by side. */
class StorageLayoutTest {
	@Test
	void fitsEverythingOnAWideScreen() {
		int[] rows = new int[12];
		java.util.Arrays.fill(rows, 5);
		StorageLayout l = StorageLayout.fit(rows, 900, 450, 0.5f, 1f);
		assertTrue(l.cols > 1, "pages go beside each other");
		assertTrue(l.width * l.scale <= 900 + 0.5f && l.height * l.scale <= 450 + 0.5f, "everything fits");
		assertEquals(0, l.y[0]);
		assertEquals(l.y[0], l.y[l.cols - 1], "the first row is one line");
		assertTrue(l.x[1] > l.x[0], "reading order left to right");
	}

	@Test
	void scrollsOnlyBelowTheSmallestSize() {
		int[] rows = new int[40];
		java.util.Arrays.fill(rows, 6);
		StorageLayout l = StorageLayout.fit(rows, 200, 100, 0.5f, 1f);
		assertEquals(0.5f, l.scale);
		assertTrue(l.height * l.scale > 100, "too many: taller than the box, so it scrolls");
		assertEquals(StorageLayout.fit(new int[0], 10, 10, 0.5f, 1f).width, 0);
	}

	@Test
	void itemsKeepTheirSlots() {
		StorageStore s = new StorageStore();
		s.put("Ender Chest (1/9)", List.of(new StorageStore.Item("", "Dirt", 1, 9), new StorageStore.Item("", "Stone", 1, 26)), 1, 5, 1);
		assertArrayEquals(new int[] {5, 0, 17}, s.cells("Ender Chest (1/9)"), "5 rows, cells from the first storage row");
		StorageStore back = new StorageStore();
		back.fromJson(s.toJson());
		assertArrayEquals(s.cells("Ender Chest (1/9)"), back.cells("Ender Chest (1/9)"), "slots survive a save");
		s.put("Old", List.of(new StorageStore.Item("", "A", 1), new StorageStore.Item("", "B", 1)), 1);
		assertArrayEquals(new int[] {1, 0, 1}, s.cells("Old"), "pages saved before 0.5.17 are packed");
		s.remove("Old");
		assertEquals(1, s.pages().size());
	}

	@Test
	void masonryFillsTheShortestColumn() {
		int[] m = StorageLayout.masonry(new int[] {100, 40, 40, 30}, 2, 6);
		assertArrayEquals(new int[] {0, 0, 1, 0, 1, 46, 1, 92, 122}, m,
				"tall page left; the short ones stack on the right; total height last");
		assertArrayEquals(new int[] {0}, StorageLayout.masonry(new int[0], 3, 6));
	}

	@Test
	void pageCommandsFromTitles() {
		assertEquals("enderchest 3", StoragePages.command("Ender Chest (3/9)"));
		assertEquals("backpack 12", StoragePages.command("Jumbo Backpack (Slot #12)"));
		assertEquals("backpack 1", StoragePages.command("Small Backpack (Slot #1)"));
		assertEquals(null, StoragePages.command("Storage"));
		assertEquals(null, StoragePages.command("Personal Vault"));
		assertTrue(StoragePages.bigView("Storage") && StoragePages.bigView("Ender Chest (1/9)")
				&& StoragePages.bigView("Greater Backpack (Slot #4)"));
		assertTrue(!StoragePages.bigView("Personal Vault") && !StoragePages.bigView("Bazaar"));
		assertTrue(StoragePages.isButton("Next Page") && !StoragePages.isButton("Hyperion"));
	}
}

package dev.senlxng.skyblockmod.ui;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.5.3: long tooltips are cut to what fits and scroll. */
class TooltipWindowTest {
	private static List<Component> lore(int n) {
		List<Component> l = new ArrayList<>();
		l.add(Component.literal("Name"));
		for (int i = 1; i < n; i++) {
			l.add(Component.literal("line " + i));
		}
		return l;
	}

	@Test
	void cutsAndScrolls() {
		TooltipWindow.reset();
		int h = 200; // (200 - 14) / 10 = 18 lines fit
		assertEquals(18, TooltipWindow.fits(h));
		List<Component> short_ = lore(10);
		TooltipWindow.apply(short_, h, 0);
		assertEquals(10, short_.size(), "fits: untouched");
		TooltipWindow.reset(); // another item
		List<Component> l = lore(40);
		TooltipWindow.apply(l, h, 1000);
		assertEquals(18, l.size());
		assertEquals("Name", l.get(0).getString());
		assertEquals("line 1", l.get(2).getString());
		assertTrue(l.get(17).getString().startsWith("▼ 24 more"));
		assertTrue(TooltipWindow.scroll(-1, 1050), "wheel down");
		List<Component> again = lore(40);
		TooltipWindow.apply(again, h, 1100);
		assertEquals("▲ 3 more", again.get(1).getString());
		assertEquals("line 4", again.get(2).getString());
		assertTrue(!TooltipWindow.scroll(-1, 5000), "no tooltip on screen: the wheel is not taken");
	}

	@Test
	void shiftLinesShowAtOnce() {
		// The same item gets more lines when Shift is pressed (Raw Craft Cost parts): jump to the bottom
		TooltipWindow.reset();
		int h = 200;
		TooltipWindow.apply(lore(15), h, 0);
		List<Component> withShift = lore(40);
		TooltipWindow.apply(withShift, h, 100);
		assertTrue(withShift.get(17).getString().contains("(end)"), withShift.get(17).getString());
		assertEquals("line 39", withShift.get(16).getString());
		// Wheel up still works from there
		assertTrue(TooltipWindow.scroll(1, 150));
		List<Component> again = lore(40);
		TooltipWindow.apply(again, h, 200);
		assertEquals("line 36", again.get(16).getString());
	}
}

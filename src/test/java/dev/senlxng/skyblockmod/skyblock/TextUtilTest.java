package dev.senlxng.skyblockmod.skyblock;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextUtilTest {
	@Test
	void cleanStripsCodesEmojiAndSpaces() {
		assertEquals("Purse: 1,234", TextUtil.clean("§6Purse:  §61,2🍭34  "));
		assertEquals("⏣ Village", TextUtil.clean(" §7⏣ §bVillage🔮"));
		assertEquals("a b", TextUtil.clean("a ​b"));
		assertEquals("", TextUtil.clean(null));
		assertEquals("", TextUtil.clean("§"));
		assertEquals("9:40pm ☀", TextUtil.clean("§79:40pm §e☀"));
	}

	@Test
	void parseNumber() {
		assertEquals(1_234_567.5, TextUtil.parseNumber("1,234,567.5 (+12)", 0), 1e-9);
		assertEquals(42, TextUtil.parseNumber("Bits:   42", 5));
		assertEquals(-3, TextUtil.parseNumber("-3", 0));
		assertTrue(Double.isNaN(TextUtil.parseNumber("abc", 0)));
		assertTrue(Double.isNaN(TextUtil.parseNumber("x", 5)));
		assertTrue(Double.isNaN(TextUtil.parseNumber(null, 0)));
		assertTrue(Double.isNaN(TextUtil.parseNumber("99999999999999999999999", 0)));
	}

	@Test
	void formatNumber() {
		assertEquals("0", TextUtil.formatNumber(0));
		assertEquals("999", TextUtil.formatNumber(999));
		assertEquals("1,000", TextUtil.formatNumber(1000));
		assertEquals("1,234,567.5", TextUtil.formatNumber(1_234_567.5));
		assertEquals("-12,345", TextUtil.formatNumber(-12_345));
		assertEquals("?", TextUtil.formatNumber(Double.NaN));
	}

	@Test
	void compactNumbersAndDurations() {
		assertEquals(300_000, TextUtil.parseCompact("300k"));
		assertEquals(1_500_000, TextUtil.parseCompact(" 1.5M "));
		assertEquals(2_000_000_000, TextUtil.parseCompact("2B"));
		assertEquals(1_234, TextUtil.parseCompact("1,234"));
		assertTrue(Double.isNaN(TextUtil.parseCompact("12 apples")));
		assertTrue(Double.isNaN(TextUtil.parseCompact("")));
		assertEquals("45s", TextUtil.formatDuration(45));
		assertEquals("6m 05s", TextUtil.formatDuration(365));
		assertEquals("1h 05m", TextUtil.formatDuration(3900));
		assertEquals(">99h", TextUtil.formatDuration(1e9));
		assertEquals("1.2M", TextUtil.formatCompact(1_234_567));
		assertEquals("45.3k", TextUtil.formatCompact(45_300));
		assertEquals("9,999", TextUtil.formatCompact(9_999));
		assertEquals(55, TextUtil.parseLevel("LV"));
		assertEquals(49, TextUtil.parseLevel("XLIX"));
		assertEquals(12, TextUtil.parseLevel("12"));
		assertEquals(-1, TextUtil.parseLevel("MAX"));
	}

	@Test
	void islandLookup() {
		assertEquals(Island.THE_END, Island.fromName("the end"));
		assertEquals(Island.SPIDERS_DEN, Island.fromName("Spider's Den"));
		assertEquals(Island.UNKNOWN, Island.fromName("Atlantis"));
		assertEquals(Island.UNKNOWN, Island.fromName(null));
	}
}

package dev.senlxng.skyblockmod.module.setting;

import com.google.gson.JsonPrimitive;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsTest {
	@Test
	void numberClampsAndSnaps() {
		NumberSetting n = new NumberSetting("n", "N", "", 50, 0, 100, 5, "%");
		n.set(123);
		assertEquals(100, n.get());
		n.set(-4);
		assertEquals(0, n.get());
		n.set(42.6);
		assertEquals(45, n.get());
		assertEquals("45%", n.display());
	}

	@Test
	void numberDecimalStepHasNoFloatNoise() {
		NumberSetting n = new NumberSetting("n", "N", "", 0.3, 0, 1, 0.1, "");
		n.set(0.1 + 0.2);
		assertEquals(0.3, n.get());
	}

	@Test
	void numberIgnoresBadJson() {
		NumberSetting n = new NumberSetting("n", "N", "", 10, 0, 100, 1, "");
		n.fromJson(new JsonPrimitive("not a number"));
		assertEquals(10, n.get());
		n.fromJson(new JsonPrimitive(999));
		assertEquals(100, n.get());
	}

	@Test
	void choiceWrapsAndLoadsByName() {
		ChoiceSetting c = new ChoiceSetting("c", "C", "", 0, "A", "B", "C");
		c.previous();
		assertEquals("C", c.selected());
		c.fromJson(new JsonPrimitive("b"));
		assertEquals("B", c.selected());
		c.fromJson(new JsonPrimitive("unknown"));
		assertEquals("B", c.selected());
	}

	@Test
	void colorRoundTrip() {
		ColorSetting c = new ColorSetting("c", "C", "", 0xFFE85CC8);
		assertEquals("#FFE85CC8", c.hex());
		c.fromJson(new JsonPrimitive("#00FF00"));
		assertEquals(0xFF00FF00, c.get());
		c.fromJson(new JsonPrimitive("garbage"));
		assertEquals(0xFF00FF00, c.get());
	}

	@Test
	void booleanAndKey() {
		BooleanSetting b = new BooleanSetting("b", "B", "", false);
		b.toggle();
		assertTrue(b.get());
		b.fromJson(new JsonPrimitive("yes"));
		assertTrue(b.get());

		KeySetting k = new KeySetting("k", "K", "", KeySetting.NONE);
		assertFalse(k.isBound());
		k.fromJson(new JsonPrimitive(72));
		assertEquals(72, k.get());
	}

	@Test
	void keyCombos() {
		KeySetting k = new KeySetting("k", "K", "", 71);
		assertEquals(new JsonPrimitive(71), k.toJson(), "one key is still saved as a number");
		k.set(new int[] {340, 71, 340, KeySetting.NONE, 72, 73});
		assertArrayEquals(new int[] {340, 71, 72}, k.keys(), "no repeats, no NONE, at most 3");
		assertEquals(72, k.get(), "main key = the last one");
		KeySetting back = new KeySetting("k", "K", "", KeySetting.NONE);
		back.fromJson(k.toJson());
		assertArrayEquals(k.keys(), back.keys(), "combo survives a save");
		back.fromJson(new JsonPrimitive(-1));
		assertFalse(back.isBound());
		k.reset();
		assertArrayEquals(new int[] {71}, k.keys());
	}
}

package dev.senlxng.skyblockmod.iteminfo;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sample lore is written from known Hypixel formats (plain text, like Component.getString()). */
class ItemInfoTest {
	private static final List<String> HYPERION = List.of(
			"Gear Score: 615",
			"Damage: +260 (+20)",
			"Strength: +150",
			"Ferocity: +30",
			"Intelligence: +350 [+15]",
			"Gemstones: [❂] [✎]",
			"",
			"Ultimate Wise V",
			"Reduces the ability mana cost of this item by 50%.",
			"",
			"Deals +50% damage to Wither mobs.",
			"Ability: Wither Impact RIGHT CLICK",
			"Mana Cost: 150",
			"",
			"This item can be reforged!",
			"a LEGENDARY DUNGEON SWORD a");

	private static Map<String, Integer> levels(Object... kv) {
		Map<String, Integer> m = new LinkedHashMap<>();
		for (int i = 0; i < kv.length; i += 2) {
			m.put((String) kv[i], (Integer) kv[i + 1]);
		}
		return m;
	}

	@Test
	void stats() {
		List<ItemInfo.Stat> s = ItemInfo.stats(HYPERION);
		assertEquals(5, s.size());
		assertEquals(new ItemInfo.Stat("GS", "+615", 'd'), s.get(0));
		assertEquals(new ItemInfo.Stat("Dmg", "+260", 'c'), s.get(1)); // reforge bonus ignored
		assertEquals(new ItemInfo.Stat("Int", "+350", 'b'), s.get(4));
		// "Mana Cost: 150" and ability text are not stats
		List<ItemInfo.Stat> armour = ItemInfo.stats(List.of("Health: +200", "Defense: +120", "Crit Damage: +15%",
				"Speed: -5", "Mining Fortune: +1,250"));
		assertEquals("+15%", armour.get(2).value());
		assertEquals("-5", armour.get(3).value());
		assertEquals("+1,250", armour.get(4).value());
		assertTrue(ItemInfo.stats(null).isEmpty());
	}

	@Test
	void type() {
		assertEquals("SWORD", ItemInfo.type(HYPERION));
		assertEquals("FISHING ROD", ItemInfo.type(List.of("Damage: +50", "EPIC FISHING ROD")));
		assertEquals("BOOTS", ItemInfo.type(List.of("VERY SPECIAL DUNGEON BOOTS")));
		assertEquals("LONGSWORD", ItemInfo.type(List.of("MYTHIC LONGSWORD")));
		assertEquals("", ItemInfo.type(List.of("Some text", "RARE")));       // material: no type
		assertEquals("", ItemInfo.type(List.of("A rare drop")));             // lower case isn't a rarity line
		assertEquals("", ItemInfo.type(null));
	}

	@Test
	void builtInDataLoads() throws IOException {
		EnchantData d = EnchantData.builtIn();
		assertEquals("Sharp", d.shortName("sharpness"));
		assertEquals(7, d.maxLevel("sharpness"));
		assertFalse(d.optimalFor("SWORD").isEmpty());
		assertEquals(d.optimalFor("SWORD"), d.optimalFor("LONGSWORD")); // same_as
		assertTrue(d.optimalFor("WAND").isEmpty());
		assertEquals("Strong Mana", d.shortName("strong_mana"));         // unknown: from the id
		assertEquals("Mystery Thing", d.shortName("ultimate_mystery_thing"));
	}

	@Test
	void enchantsAndMissing() {
		EnchantData d = EnchantData.parse(new StringReader("{\"enchants\":{\"sharpness\":[\"Sharp\",7],"
				+ "\"critical\":[\"Crit\",7],\"ultimate_wise\":[\"Ult Wise\",5],\"smite\":[\"Smite\",7]},"
				+ "\"optimal\":{\"SWORD\":[\"sharpness|smite\",\"critical\",\"ultimate\",\"turbo_*\"]},"
				+ "\"same_as\":{\"LONGSWORD\":\"SWORD\"}}"));
		var e = ItemInfo.enchants(levels("sharpness", 7, "critical", 6, "ultimate_wise", 5), d);
		assertEquals("Ult Wise", e.get(0).shortName()); // ultimate first
		assertTrue(e.get(0).ultimate());
		assertEquals("Crit", e.get(1).shortName());
		assertFalse(e.get(1).max());                    // 6 of 7
		assertTrue(e.get(2).max());                     // Sharp 7

		// Smite fills the sharpness|smite slot; no ultimate and no turbo
		assertEquals(List.of("Ultimate", "Turbo"), ItemInfo.missing(levels("smite", 7, "critical", 7), "SWORD", d));
		assertEquals(List.of("Sharp/Smite", "Crit"),
				ItemInfo.missing(levels("ultimate_wise", 5, "turbo_wheat", 5), "LONGSWORD", d));
		assertTrue(ItemInfo.missing(levels(), "WAND", d).isEmpty()); // no list for wands
	}

	@Test
	void brokenDataIsEmptyNotACrash() {
		EnchantData d = EnchantData.parse(new StringReader("{\"enchants\":{\"x\":5},\"optimal\":{\"SWORD\":7}}"));
		assertEquals(0, d.maxLevel("x"));
		assertTrue(d.optimalFor("SWORD").isEmpty());
	}
}

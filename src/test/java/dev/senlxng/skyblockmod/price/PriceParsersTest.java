package dev.senlxng.skyblockmod.price;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PriceParsersTest {
	private static Reader sample(String name) {
		return new InputStreamReader(PriceParsersTest.class.getResourceAsStream("/samples/" + name), StandardCharsets.UTF_8);
	}

	@Test
	void bazaarKeepsQuickStatusOnly() throws IOException {
		PriceParsers.Bazaar b = PriceParsers.bazaar(sample("bazaar.json"));
		assertEquals(1317.7, b.buy().get("ENCHANTED_DIAMOND"));
		assertEquals(1300.1, b.sell().get("ENCHANTED_DIAMOND"));
		assertEquals(2_450_000.0, b.sell().get("ENCHANTMENT_ULTIMATE_WISE_5"));
		assertFalse(b.sell().containsKey("DEAD_ITEM")); // zero price = no price
	}

	@Test
	void bazaarFailureIsAnError() {
		assertThrows(IOException.class, () -> PriceParsers.bazaar(new StringReader("{\"success\":false,\"cause\":\"x\"}")));
		assertThrows(Exception.class, () -> PriceParsers.bazaar(new StringReader("<html>")));
	}

	@Test
	void flatListSkipsNonNumbers() throws IOException {
		Map<String, Double> m = PriceParsers.flat(sample("lowestbins.json"));
		assertEquals(447_500_000.0, m.get("HYPERION"));
		assertEquals(1_200.0, m.get("ZAP_RUNE_1"));
		assertFalse(m.containsKey("WEIRD"));
		assertFalse(m.containsKey("TEXT"));
		assertTrue(PriceParsers.flat(new StringReader("{}")).isEmpty());
	}

	@Test
	void format() {
		assertEquals("447.5M", PriceFormat.coins(447_500_000, true));
		assertEquals("447,500,000", PriceFormat.coins(447_500_000, false));
		assertEquals("1,318", PriceFormat.coins(1317.7, true));
		assertEquals("2.3", PriceFormat.coins(2.3, true));
		assertEquals("84.3k", PriceFormat.coins(84_337.6, true));
		assertEquals("?", PriceFormat.coins(Double.NaN, true));
	}
}

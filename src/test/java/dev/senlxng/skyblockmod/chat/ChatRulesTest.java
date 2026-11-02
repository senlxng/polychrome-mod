package dev.senlxng.skyblockmod.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ChatRulesTest {
	@Test
	void textAndRegexRules() {
		ChatRules r = new ChatRules();
		assertNull(r.add("watchdog"));
		assertNull(r.add("regex:^\\[NPC\\] Kat: "));
		assertNotNull(r.match("[WATCHDOG ANNOUNCEMENT] Watchdog has banned 1,234 players"));
		assertNotNull(r.match("[NPC] Kat: Hello there"));
		assertNull(r.match("Kat: [NPC] not at start"));
		assertEquals(1, r.all().get(0).hits);
	}

	@Test
	void badRulesAreRefused() {
		ChatRules r = new ChatRules();
		assertNotNull(r.add("   "));
		assertNotNull(r.add("regex:"));
		assertNotNull(r.add("regex:(unclosed"));
		assertNull(r.add("hello"));
		assertNotNull(r.add("HELLO")); // duplicate
		assertEquals(1, r.size());
	}

	@Test
	void removeByNumberOrText() {
		ChatRules r = new ChatRules();
		r.add("a");
		r.add("b");
		r.add("c");
		assertEquals("b", r.remove("2").text);
		assertEquals("c", r.remove("C").text);
		assertNull(r.remove("9"));
		assertEquals(1, r.size());
	}

	@Test
	void builtIns() {
		boolean[] on = new boolean[BuiltInFilters.Filter.values().length];
		java.util.Arrays.fill(on, true);
		assertEquals(BuiltInFilters.Filter.ZERO_INTEREST, BuiltInFilters.match(
				"Since you've been away you earned 0 coins as interest in your personal bank account!", on));
		assertNull(BuiltInFilters.match(
				"Since you've been away you earned 10 coins as interest in your personal bank account!", on));
		assertEquals(BuiltInFilters.Filter.LOBBY_JOINS, BuiltInFilters.match(" >>> [MVP++] Someone joined the lobby! <<<", on));
		assertEquals(BuiltInFilters.Filter.ABILITY_DAMAGE, BuiltInFilters.match("Your Implosion hit 3 enemies for 1,234.5 damage.", on));
		assertEquals(BuiltInFilters.Filter.BLOCKS_IN_WAY, BuiltInFilters.match("There are blocks in the way!", on));
		assertEquals(BuiltInFilters.Filter.PROFILE_INFO, BuiltInFilters.match("Profile ID: 1234-abcd", on));
		assertEquals(BuiltInFilters.Filter.KILL_COMBO, BuiltInFilters.match("+5 Kill Combo +3% ✯ Magic Find", on));
		on[BuiltInFilters.Filter.ZERO_INTEREST.ordinal()] = false;
		assertNull(BuiltInFilters.match("you earned 0 coins as interest", on));
	}
}

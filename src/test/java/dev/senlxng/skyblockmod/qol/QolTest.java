package dev.senlxng.skyblockmod.qol;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QolTest {
	@Test
	void abilityLore() {
		Cooldowns.Ability a = Cooldowns.ability(List.of("Damage: +260", "", "Ability: Wither Impact  RIGHT CLICK",
				"Teleports you 10 blocks ahead", "Mana Cost: 150", "Cooldown: 5s"));
		assertNotNull(a);
		assertEquals("Wither Impact", a.name());
		assertTrue(a.rightClick());
		assertEquals(5, a.seconds());
		assertEquals(90, Cooldowns.ability(List.of("Ability: Ragnarok RIGHT CLICK", "Cooldown: 1m 30s")).seconds());
		assertNull(Cooldowns.ability(List.of("Ability: Instant Transmission RIGHT CLICK", "Mana Cost: 50"))); // no cooldown
		assertNull(Cooldowns.ability(List.of("Cooldown: 5s")));
		assertEquals(3, Cooldowns.onCooldown("This ability is on cooldown for 3s."));
		assertTrue(Double.isNaN(Cooldowns.onCooldown("You do not have enough mana")));
	}

	@Test
	void cooldownTimers() {
		Cooldowns c = new Cooldowns();
		assertTrue(c.used("Wither Impact", 5, 0));
		assertFalse(c.used("Wither Impact", 5, 1000)); // still running
		c.used("Ragnarok", 30, 0);
		assertEquals("Wither Impact", c.active(1000).get(0).name);
		assertEquals(4, c.find("Wither Impact").left(1000), 1e-9);
		c.sync("Wither Impact", 2, 1000);
		assertEquals(2, c.find("Wither Impact").left(1000), 1e-9);
		assertEquals(1, c.active(6000).size()); // Wither Impact done
	}

	@Test
	void storage() {
		StorageStore s = new StorageStore();
		assertTrue(StorageStore.isStorage("Ender Chest (2/9)"));
		assertTrue(StorageStore.isStorage("Jumbo Backpack (Slot #3)"));
		assertFalse(StorageStore.isStorage("Storage"));
		s.put("Jumbo Backpack (Slot #3)", List.of(new StorageStore.Item("ASPECT_OF_THE_END", "Aspect of the End", 1)), 5);
		s.put("Ender Chest (10/9)", List.of(new StorageStore.Item("", "Dirt", 64)), 1);
		s.put("Ender Chest (2/9)", List.of(new StorageStore.Item("HYPERION", "Hyperion", 1),
				new StorageStore.Item("ENCHANTED_DIAMOND", "Enchanted Diamond", 32)), 1);
		assertEquals(List.of("Ender Chest (2/9)", "Ender Chest (10/9)", "Jumbo Backpack (Slot #3)"), List.copyOf(s.pages().keySet()));
		List<StorageStore.Hit> h = s.search("aspect end");
		assertEquals(1, h.size());
		assertEquals("Jumbo Backpack (Slot #3)", h.get(0).page());
		assertEquals(1, s.search("enchanted diamond").size());
		assertTrue(s.search("  ").isEmpty());
		StorageStore copy = new StorageStore();
		copy.fromJson(s.toJson());
		assertEquals(4, copy.itemCount());
		assertEquals(5, copy.seenAt("Jumbo Backpack (Slot #3)"));
	}

	@Test
	void session() {
		Session s = new Session(0, 1_000_000);
		assertTrue(s.lines(1000, 1_000_000).isEmpty()); // nothing happened
		s.xp("Combat", 120_000);
		s.xp("Farming", 50_000);
		s.xp("Combat", 30_000);
		s.drop(2_000_000);
		s.drop(Double.NaN);
		List<String> l = s.lines(2 * 3600_000L, 3_500_000);
		assertEquals("Session: 2h 00m · coins +2.5M", l.get(0));
		assertEquals("XP: Combat +150k, Farming +50k", l.get(1));
		assertEquals("Rare drops: 2 worth 2M", l.get(2));
	}

	@Test
	void tabSections() {
		String[] raw = {"§a§lPlayers (3)", "§b[MVP+] Steve", "§7Alex", "", "§b§lArea: §7Hub", " Server: §8mini12",
				"§e§lSkills:", " Farming 50: §aMAX", " Combat 30: §e45%", "", "§6§lStats:", " Speed: §f✦400"};
		String[] clean = new String[raw.length];
		boolean[] ind = new boolean[raw.length];
		for (int i = 0; i < raw.length; i++) {
			clean[i] = raw[i].replaceAll("§.", "");
			ind[i] = clean[i].startsWith(" ");
		}
		List<TabLayout.Section> s = TabLayout.sections(raw, clean, ind, raw.length, false, 10);
		assertEquals(4, s.size());
		assertEquals("§a§lPlayers (3)", s.get(0).title());
		assertTrue(s.get(0).lines().isEmpty()); // players hidden
		assertEquals(2, s.get(2).lines().size());
		List<TabLayout.Section> withPlayers = TabLayout.sections(raw, clean, ind, raw.length, true, 1);
		assertEquals(1, withPlayers.get(0).lines().size()); // cut to 1 line
	}
}

package dev.senlxng.skyblockmod.profile;

import dev.senlxng.skyblockmod.skyblock.Skill;
import dev.senlxng.skyblockmod.slayer.SlayerType;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileDataTest {
	private static final String UUID = "abc123";

	static String profiles() throws IOException {
		String armor = blob(new String[][] {{"BOOTS", "§6Boots"}, {"LEGS", "§6Leggings"}, {"CHEST", "§6Chestplate"},
				{"HELM", "§6Helmet"}});
		String acc = blob(new String[][] {{"KUUDRA_CORE", "§dCore"}, null, {"POCKET", "§9Pocket"}});
		return """
				{"success":true,"profiles":[
				 {"profile_id":"p1","cute_name":"Apple","selected":false,"members":{"abc123":{}}},
				 {"profile_id":"p2","cute_name":"Banana","game_mode":"ironman","selected":true,
				  "banking":{"balance":1500000.5},
				  "members":{"abc123":{
				   "player_data":{"experience":{"SKILL_MINING":111672425,"SKILL_COMBAT":0,"SKILL_RUNECRAFTING":94450}},
				   "leveling":{"experience":25050},
				   "fairy_soul":{"total_collected":240},
				   "currencies":{"coin_purse":4200.0},
				   "profile":{"bank_account":7000},
				   "dungeons":{"dungeon_types":{"catacombs":{"experience":569809640}},
				     "player_classes":{"mage":{"experience":0}},"selected_dungeon_class":"mage"},
				   "slayer":{"slayer_bosses":{"zombie":{"xp":1000000},"wolf":{"xp":249}}},
				   "skill_tree":{"experience":{"mining":200000}},
				   "mining_core":{"powder_mithril":100,"powder_spent_mithril":900},
				   "inventory":{"inv_armor":{"data":"%s"},"bag_contents":{"talisman_bag":{"data":"%s"}}},
				   "pets_data":{"pets":[
				     {"type":"SHEEP","tier":"RARE","exp":0,"active":false},
				     {"type":"GOLDEN_DRAGON","tier":"LEGENDARY","exp":0,"active":true,"heldItem":"DRAGON_CLAW"}]}
				  }}}
				]}""".formatted(armor, acc);
	}

	@Test
	void readsSelectedProfile() throws IOException {
		ProfileData d = ProfileData.parse("bob", UUID, null, profiles(), null);
		assertEquals("Banana", d.profile.cuteName());
		assertEquals("ironman", d.profile.mode());
		assertEquals(2, d.profiles.size());
		assertEquals(60.0, d.skills.get(Skill.MINING), 0.01); // max level
		assertEquals(0.0, d.skills.get(Skill.COMBAT), 0.01);
		assertFalse(d.skillsHidden);
		assertEquals(250.5, d.skyblockLevel, 0.001);
		assertEquals(240, d.fairySouls);
		assertEquals(4200, d.purse, 0.1);
		assertEquals(1500000.5, d.bank, 0.1);
		assertEquals(7000, d.personalBank, 0.1);
		assertTrue(d.cataLevel > 49);
		assertEquals("Mage", d.selectedClass);
		assertEquals(5, d.classes.size());
		assertEquals(9, d.slayers.stream().filter(s -> s.type() == SlayerType.ZOMBIE).findFirst().get().level());
		assertEquals(2, d.slayers.stream().filter(s -> s.type() == SlayerType.WOLF).findFirst().get().level());
		assertEquals(6, d.hotmLevel); // 197k..347k
		assertEquals(1000, d.mithrilPowder);
		assertEquals(-1, d.gemstonePowder);
		assertFalse(d.inventoryHidden);
		assertEquals("HELM", d.armor.get(3).id());
		assertEquals(2, d.accessories.size()); // empty slot dropped
		assertEquals("Golden Dragon", d.pets.get(0).displayName()); // active first
		assertEquals("DRAGON_CLAW", d.pets.get(0).heldItem());
	}

	@Test
	void otherProfileAndHiddenParts() throws IOException {
		ProfileData d = ProfileData.parse("bob", UUID, null, profiles(), "p1");
		assertEquals("Apple", d.profile.cuteName());
		assertTrue(d.skillsHidden);
		assertTrue(d.inventoryHidden);
		assertTrue(d.bankHidden);
		assertTrue(Double.isNaN(d.purse));
	}

	@Test
	void badInputNeverThrows() {
		assertNull(ProfileData.parse("x", UUID, "nope", "{oops", null).profile);
		assertNull(ProfileData.parse("x", UUID, null, null, null).profile);
		assertNull(ProfileData.parse("x", UUID, null, "{\"profiles\":null}", null).profile);
	}

	@Test
	void netWorthAddsCoinsAndItems() throws IOException {
		ProfileData d = ProfileData.parse("bob", UUID, null, profiles(), null);
		double[] nw = d.netWorth(id -> id.equals("HELM") ? 1000 : Double.NaN);
		assertEquals(4200 + 1500000.5 + 7000, nw[0], 0.1);
		assertEquals(1000, nw[1], 0.1);
	}

	@Test
	void levelTables() {
		assertEquals(0, ProfileData.slayerLevel(SlayerType.ENDERMAN, 9));
		assertEquals(1, ProfileData.slayerLevel(SlayerType.ENDERMAN, 10));
		assertEquals(5, ProfileData.slayerLevel(SlayerType.VAMPIRE, 99_999));
		assertEquals(1, ProfileData.hotmLevel(0));
		assertEquals(10, ProfileData.hotmLevel(5_000_000));
		assertEquals(1.0, ProfileData.skillLevel(Skill.MINING, 50), 0.001);
	}

	@Test
	void playerActionCommands() {
		assertEquals("p invite Bob_1", PlayerActions.command(PlayerActions.Action.INVITE, "Bob_1"));
		assertEquals("trade Bob", PlayerActions.command(PlayerActions.Action.TRADE, " Bob "));
		assertEquals("f add Bob", PlayerActions.command(PlayerActions.Action.FRIEND, "Bob"));
		assertNull(PlayerActions.command(PlayerActions.Action.KICK, "bad name; /x"));
		assertNull(PlayerActions.command(PlayerActions.Action.VIEW, "Bob"));
		assertNull(PlayerActions.command(PlayerActions.Action.COPY, "Bob"));
	}

	/** Hypixel-style inventory blob: gzip NBT {i: [{Count, tag:{display:{Name}, ExtraAttributes:{id}}}]}; row = {id, name}. */
	static String blob(String[][] items) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(bytes))) {
			out.writeByte(10);
			out.writeUTF("");
			out.writeByte(9);
			out.writeUTF("i");
			out.writeByte(10);
			out.writeInt(items.length);
			for (String[] it : items) {
				if (it != null) {
					out.writeByte(1);
					out.writeUTF("Count");
					out.writeByte(1);
					out.writeByte(10);
					out.writeUTF("tag");
					out.writeByte(10);
					out.writeUTF("display");
					out.writeByte(8);
					out.writeUTF("Name");
					out.writeUTF(it[1]);
					out.writeByte(0);
					out.writeByte(10);
					out.writeUTF("ExtraAttributes");
					out.writeByte(8);
					out.writeUTF("id");
					out.writeUTF(it[0]);
					out.writeByte(0);
					out.writeByte(0);
				}
				out.writeByte(0);
			}
			out.writeByte(0);
		}
		return Base64.getEncoder().encodeToString(bytes.toByteArray());
	}
}

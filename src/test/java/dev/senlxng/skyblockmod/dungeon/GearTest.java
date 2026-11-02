package dev.senlxng.skyblockmod.dungeon;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GearTest {
	@Test
	void readsWeaponAndArmorSet() throws IOException {
		String armor = blob(new String[][] {
				{"§d✪✪✪✪✪ Ancient Necron's Boots §c➎", "§6§lLEGENDARY DUNGEON BOOTS"},
				{"§dAncient Necron's Leggings", "§6§lLEGENDARY DUNGEON LEGGINGS"},
				{"§dWise Necron's Chestplate", "§6§lLEGENDARY DUNGEON CHESTPLATE"},
				{"§dNecron's Helmet", "§6§lLEGENDARY DUNGEON HELMET"}});
		String inv = blob(new String[][] {
				{"§aAspect of the Void", "§5§lEPIC SWORD"},
				null,
				{"§6Heroic Hyperion ✪✪✪✪✪", "§7Damage: +260", "", "§d§lMYTHIC DUNGEON SWORD"}});
		JsonObject member = JsonParser.parseString("{\"inventory\":{\"inv_armor\":{\"type\":0,\"data\":\"" + armor
				+ "\"},\"inv_contents\":{\"type\":0,\"data\":\"" + inv + "\"}}}").getAsJsonObject();
		Gear g = Gear.parse(member);
		assertFalse(g.hidden);
		assertEquals("Aspect of the Void", g.weapon); // first weapon in the hotbar
		assertEquals("Necron's armor", g.armor);
	}

	@Test
	void partialAndMixedArmor() throws IOException {
		List<Gear.Item> three = Gear.items(blob(new String[][] {
				null, {"Storm's Leggings", "x"}, {"Storm's Chestplate", "x"}, {"Storm's Helmet", "x"}}));
		assertEquals("Storm's armor (3/4)", Gear.armorName(three));
		List<Gear.Item> mixed = Gear.items(blob(new String[][] {
				{"Farm Suit Boots", "x"}, {"Goldor's Leggings", "x"}, {"Storm's Chestplate", "x"}, {"Warden Helmet", "x"}}));
		assertEquals("Warden Helmet", Gear.armorName(mixed));
	}

	@Test
	void hiddenWithoutInventoryApi() {
		Gear g = Gear.parse(JsonParser.parseString("{\"dungeons\":{}}").getAsJsonObject());
		assertTrue(g.hidden);
		assertEquals("", g.weapon);
	}

	@Test
	void badDataIsQuiet() {
		JsonObject member = JsonParser.parseString("{\"inventory\":{\"inv_armor\":{\"data\":\"bm90IG5idA==\"}}}").getAsJsonObject();
		Gear g = Gear.parse(member);
		assertEquals("", g.armor);
	}

	@Test
	void cleansNames() {
		assertEquals("Heroic Hyperion", Gear.cleanName("§d✪✪✪✪✪ §6Heroic Hyperion §c➎"));
	}

	/** Builds a Hypixel-style inventory blob: gzip NBT {i: [{id, Count, tag:{display:{Name, Lore}}}]}. */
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
					out.writeByte(2);
					out.writeUTF("id");
					out.writeShort(276);
					out.writeByte(1);
					out.writeUTF("Count");
					out.writeByte(1);
					out.writeByte(10);
					out.writeUTF("tag");
					out.writeByte(10);
					out.writeUTF("display");
					out.writeByte(8);
					out.writeUTF("Name");
					out.writeUTF(it[0]);
					out.writeByte(9);
					out.writeUTF("Lore");
					out.writeByte(8);
					out.writeInt(it.length - 1);
					for (int i = 1; i < it.length; i++) {
						out.writeUTF(it[i]);
					}
					out.writeByte(0); // end display
					out.writeByte(0); // end tag
				}
				out.writeByte(0); // end item
			}
			out.writeByte(0); // end root
		}
		return Base64.getEncoder().encodeToString(bytes.toByteArray());
	}
}

package dev.senlxng.skyblockmod.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Minecraft 26.3 numbers keys with SDL scancodes; old GLFW numbers in the config get converted. */
class KeyMigrationTest {
	@Test
	void tableMatchesMinecraftsOwnNumbers() {
		assertEquals(InputConstants.KEY_O, GlfwToSdl.key(79));
		assertEquals(InputConstants.KEY_A, GlfwToSdl.key(65));
		assertEquals(InputConstants.KEY_C, GlfwToSdl.key(67));
		assertEquals(InputConstants.KEY_L, GlfwToSdl.key(76));
		assertEquals(InputConstants.KEY_N, GlfwToSdl.key(78));
		assertEquals(InputConstants.KEY_0, GlfwToSdl.key(48));
		assertEquals(InputConstants.KEY_1, GlfwToSdl.key(49));
		assertEquals(InputConstants.KEY_SPACE, GlfwToSdl.key(32));
		assertEquals(InputConstants.KEY_RETURN, GlfwToSdl.key(257));
		assertEquals(InputConstants.KEY_ESCAPE, GlfwToSdl.key(256));
		assertEquals(InputConstants.KEY_RIGHT, GlfwToSdl.key(262));
		assertEquals(InputConstants.KEY_UP, GlfwToSdl.key(265));
		assertEquals(InputConstants.KEY_F1, GlfwToSdl.key(290));
		assertEquals(InputConstants.KEY_F12, GlfwToSdl.key(301));
		assertEquals(InputConstants.KEY_NUMPAD0, GlfwToSdl.key(320));
		assertEquals(InputConstants.KEY_NUMPAD9, GlfwToSdl.key(329));
		assertEquals(InputConstants.KEY_LSHIFT, GlfwToSdl.key(340));
		assertEquals(InputConstants.KEY_RSHIFT, GlfwToSdl.key(344));
		assertEquals(InputConstants.KEY_LALT, GlfwToSdl.key(342));
		assertEquals(InputConstants.KEY_LCONTROL, GlfwToSdl.key(341));
		assertEquals(InputConstants.KEY_GRAVE, GlfwToSdl.key(96));
	}

	@Test
	void savedKeysAndRulesAreConverted() {
		JsonObject root = ConfigMigrations.migrate(JsonParser.parseString("{\"version\":3,\"modules\":{"
				+ "\"item_list\":{\"settings\":{\"toggle_key\":79,\"compare_key\":67,\"icon_scale\":79}},"
				+ "\"safeguards\":{\"settings\":{\"bypass\":342}},"
				+ "\"zoom\":{\"settings\":{\"key\":-1}},"
				+ "\"command_hotkeys\":{\"settings\":{\"key_pets\":[340,71]}},"
				+ "\"hotkey_rules\":{\"data\":{\"rules\":[{\"key\":82,\"branches\":[{\"if\":["
				+ "{\"type\":\"KEY_HELD\",\"value\":\"340\"},{\"type\":\"ISLAND\",\"value\":\"79\"}]}]}]}}}}")
				.getAsJsonObject());
		JsonObject m = root.getAsJsonObject("modules");
		JsonObject il = m.getAsJsonObject("item_list").getAsJsonObject("settings");
		assertEquals(InputConstants.KEY_O, il.get("toggle_key").getAsInt());
		assertEquals(InputConstants.KEY_C, il.get("compare_key").getAsInt());
		assertEquals(79, il.get("icon_scale").getAsInt(), "not a key setting: untouched");
		assertEquals(InputConstants.KEY_LALT, m.getAsJsonObject("safeguards").getAsJsonObject("settings").get("bypass").getAsInt());
		assertEquals(-1, m.getAsJsonObject("zoom").getAsJsonObject("settings").get("key").getAsInt());
		var combo = m.getAsJsonObject("command_hotkeys").getAsJsonObject("settings").getAsJsonArray("key_pets");
		assertEquals(InputConstants.KEY_LSHIFT, combo.get(0).getAsInt());
		assertEquals(InputConstants.KEY_G, combo.get(1).getAsInt());
		JsonObject rule = m.getAsJsonObject("hotkey_rules").getAsJsonObject("data").getAsJsonArray("rules").get(0).getAsJsonObject();
		assertEquals(InputConstants.KEY_R, rule.get("key").getAsInt());
		var conds = rule.getAsJsonArray("branches").get(0).getAsJsonObject().getAsJsonArray("if");
		assertEquals(String.valueOf(InputConstants.KEY_LSHIFT), conds.get(0).getAsJsonObject().get("value").getAsString());
		assertEquals("79", conds.get(1).getAsJsonObject().get("value").getAsString(), "only key blocks change");
	}
}

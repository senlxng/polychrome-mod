package dev.senlxng.skyblockmod.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigMigrationsTest {
	private static JsonObject migrate(String json) {
		return ConfigMigrations.migrate(JsonParser.parseString(json).getAsJsonObject());
	}

	@Test
	void unversionedFileIsUpgraded() {
		JsonObject root = migrate("{}");
		assertEquals(ConfigMigrations.CURRENT_VERSION, root.get("version").getAsInt());
		assertTrue(root.get("modules").isJsonObject());
	}

	@Test
	void currentFileIsKept() {
		JsonObject root = migrate("{\"version\":2,\"modules\":{\"debug_overlay\":{\"enabled\":true}}}");
		assertTrue(root.getAsJsonObject("modules").getAsJsonObject("debug_overlay").get("enabled").getAsBoolean());
	}

	@Test
	void v1CornerBecomesHudPosition() {
		JsonObject root = migrate("{\"version\":1,\"modules\":{\"debug_overlay\":{\"enabled\":true,"
				+ "\"settings\":{\"corner\":\"Top left\",\"opacity\":50}}}}");
		JsonObject debug = root.getAsJsonObject("modules").getAsJsonObject("debug_overlay");
		assertFalse(debug.getAsJsonObject("settings").has("corner"));
		assertEquals(50, debug.getAsJsonObject("settings").get("opacity").getAsInt());
		JsonObject timings = debug.getAsJsonObject("hud").getAsJsonObject("timings");
		assertEquals(0f, timings.get("x").getAsFloat());
		assertEquals(0f, timings.get("y").getAsFloat());
		assertEquals(ConfigMigrations.CURRENT_VERSION, root.get("version").getAsInt());
	}

	@Test
	void v1TopRightCornerGoesRight() {
		JsonObject root = migrate("{\"version\":1,\"modules\":{\"debug_overlay\":{\"settings\":{\"corner\":\"Top right\"}}}}");
		JsonObject timings = root.getAsJsonObject("modules").getAsJsonObject("debug_overlay")
				.getAsJsonObject("hud").getAsJsonObject("timings");
		assertEquals(1f, timings.get("x").getAsFloat());
	}

	@Test
	void v1WithoutDebugOverlayIsFine() {
		JsonObject root = migrate("{\"version\":1,\"modules\":{}}");
		assertEquals(ConfigMigrations.CURRENT_VERSION, root.get("version").getAsInt());
	}

	@Test
	void v2OldDefaultPositionsGoToTheNewLayout() {
		JsonObject root = migrate("{\"version\":2,\"modules\":{"
				+ "\"item_info\":{\"hud\":{\"held_item\":{\"x\":1.0,\"y\":0.42,\"scale\":1.0}}},"   // old default
				+ "\"skill_tracker\":{\"hud\":{\"skill\":{\"x\":0.7,\"y\":0.35,\"scale\":1.0}}},"  // moved by the player
				+ "\"quest_tracker\":{\"hud\":{\"quests\":{\"x\":0.0,\"y\":0.42,\"scale\":1.5}}}," // resized: keep
				+ "\"scoreboard\":{\"hud\":{\"scoreboard\":{\"x\":1.0,\"y\":0.5}}}}}");               // unchanged default
		JsonObject modules = root.getAsJsonObject("modules");
		assertEquals(ConfigMigrations.CURRENT_VERSION, root.get("version").getAsInt());
		assertFalse(modules.getAsJsonObject("item_info").getAsJsonObject("hud").has("held_item"));
		assertEquals(0.7f, modules.getAsJsonObject("skill_tracker").getAsJsonObject("hud")
				.getAsJsonObject("skill").get("x").getAsFloat(), 1e-6);
		assertTrue(modules.getAsJsonObject("quest_tracker").getAsJsonObject("hud").has("quests"));
		assertTrue(modules.getAsJsonObject("scoreboard").getAsJsonObject("hud").has("scoreboard"));
	}

	@Test
	void olderFilesAreBackedUpBeforeUpgrading(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
		java.nio.file.Path file = dir.resolve("polychrome.json");
		java.nio.file.Files.writeString(file, "{\"version\":2,\"modules\":{}}");
		ConfigManager.backupBeforeUpgrade(file, JsonParser.parseString("{\"version\":2}").getAsJsonObject());
		assertTrue(java.nio.file.Files.exists(dir.resolve("polychrome.json.v2.bak")));
		// Already current: no backup
		java.nio.file.Path current = dir.resolve("current.json");
		java.nio.file.Files.writeString(current, "{}");
		ConfigManager.backupBeforeUpgrade(current, JsonParser.parseString(
				"{\"version\":" + ConfigMigrations.CURRENT_VERSION + "}").getAsJsonObject());
		assertFalse(java.nio.file.Files.exists(dir.resolve("current.json.v" + ConfigMigrations.CURRENT_VERSION + ".bak")));
	}
}

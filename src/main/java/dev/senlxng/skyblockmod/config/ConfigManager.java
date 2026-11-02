package dev.senlxng.skyblockmod.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.senlxng.skyblockmod.Polychrome;
import dev.senlxng.skyblockmod.hud.HudElement;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Reads and writes {@code config/polychrome.json}:
 * {@code {"version": 2, "modules": {"<id>": {"enabled": .., "settings": {..}, "hud": {..}}}}}.
 *
 * <p>Any change calls {@link #markDirty()}. One second after the last change, the config is
 * turned into JSON on the main thread (cheap) and written to disk on a background thread.
 * On game exit it is saved immediately.
 */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final long SAVE_DELAY_MS = 1000;

	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "Polychrome-Config");
		t.setDaemon(true);
		return t;
	});

	private static volatile boolean dirty;
	private static long dirtySince;
	private static boolean loading;

	private ConfigManager() {
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(Polychrome.MOD_ID + ".json");
	}

	/** Schedules a save. Cheap; safe to call often. */
	public static void markDirty() {
		if (loading) {
			return;
		}
		if (!dirty) {
			dirtySince = System.currentTimeMillis();
		}
		dirty = true;
	}

	/** Call every client tick: saves once changes have settled. */
	public static void tick() {
		if (dirty && System.currentTimeMillis() - dirtySince >= SAVE_DELAY_MS) {
			saveAsync();
		}
	}

	// ---- Load ----

	private static boolean firstRun;

	/** True when there was no config file at start (Polychrome was just installed). */
	public static boolean firstRun() {
		return firstRun;
	}

		public static void load() {
		Path file = path();
		loading = true;
		try {
			if (!Files.exists(file)) {
				firstRun = true; // nothing saved yet: a new install
				for (Module m : ModuleManager.all()) {
					setEnabledFromConfig(m, m.enabledByDefault());
				}
				dirty = true; // write a fresh file with defaults
				dirtySince = 0;
				return;
			}
			JsonObject root;
			try {
				String text = Files.readString(file, StandardCharsets.UTF_8);
				JsonObject parsed = JsonParser.parseString(text).getAsJsonObject();
				backupBeforeUpgrade(file, parsed);
				root = ConfigMigrations.migrate(parsed);
			} catch (Exception e) {
				Polychrome.LOGGER.error("Config file is broken, keeping a copy and using defaults", e);
				backupBroken(file);
				root = ConfigMigrations.migrate(new JsonObject());
			}
			apply(root);
		} finally {
			loading = false;
		}
	}

	static void apply(JsonObject root) {
		JsonObject modules = root.getAsJsonObject("modules");
		for (Module m : ModuleManager.all()) {
			JsonElement el = modules == null ? null : modules.get(m.id);
			if (el == null || !el.isJsonObject()) {
				setEnabledFromConfig(m, m.enabledByDefault());
				continue;
			}
			JsonObject obj = el.getAsJsonObject();
			JsonElement enabled = obj.get("enabled");
			setEnabledFromConfig(m, enabled != null && enabled.isJsonPrimitive()
					? enabled.getAsBoolean() : m.enabledByDefault());
			JsonObject settings = obj.has("settings") && obj.get("settings").isJsonObject()
					? obj.getAsJsonObject("settings") : new JsonObject();
			for (Setting s : m.settings()) {
				try {
					s.fromJson(settings.get(s.id));
				} catch (Exception e) {
					Polychrome.LOGGER.warn("Bad value for {}.{}, using default", m.id, s.id);
				}
			}
			try {
				m.loadData(obj.has("data") && obj.get("data").isJsonObject() ? obj.getAsJsonObject("data") : new JsonObject());
			} catch (Exception e) {
				Polychrome.LOGGER.warn("Bad saved data for {}, starting empty", m.id, e);
			}
			JsonObject hud = obj.has("hud") && obj.get("hud").isJsonObject()
					? obj.getAsJsonObject("hud") : new JsonObject();
			for (HudElement h : m.huds()) {
				try {
					h.fromJson(hud.get(h.id));
				} catch (Exception e) {
					Polychrome.LOGGER.warn("Bad HUD position for {}.{}, using default", m.id, h.id);
					h.reset();
				}
			}
		}
	}

	private static void setEnabledFromConfig(Module m, boolean value) {
		m.setEnabledSilently(value);
	}

	/**
	 * Before an older config is upgraded to the current format, keep the old file as
	 * {@code polychrome.json.v<old>.bak}, so nothing is lost if an upgrade goes wrong.
	 */
	static void backupBeforeUpgrade(Path file, JsonObject root) {
		int version = root.has("version") && root.get("version").isJsonPrimitive() ? root.get("version").getAsInt() : 0;
		if (version >= ConfigMigrations.CURRENT_VERSION) {
			return;
		}
		try {
			Files.copy(file, file.resolveSibling(file.getFileName() + ".v" + version + ".bak"), StandardCopyOption.REPLACE_EXISTING);
			Polychrome.LOGGER.info("Upgrading config from version {} to {} (old file kept as .v{}.bak)",
					version, ConfigMigrations.CURRENT_VERSION, version);
		} catch (IOException e) {
			Polychrome.LOGGER.warn("Could not back up the config before upgrading it", e);
		}
	}

		private static void backupBroken(Path file) {
		try {
			Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			Polychrome.LOGGER.warn("Could not back up broken config", e);
		}
	}

	// ---- Save ----

	static JsonObject toJson() {
		JsonObject root = new JsonObject();
		root.addProperty("version", ConfigMigrations.CURRENT_VERSION);
		JsonObject modules = new JsonObject();
		for (Module m : ModuleManager.all()) {
			JsonObject obj = new JsonObject();
			obj.addProperty("enabled", m.isEnabled());
			JsonObject settings = new JsonObject();
			for (Setting s : m.settings()) {
				settings.add(s.id, s.toJson());
			}
			obj.add("settings", settings);
			if (!m.huds().isEmpty()) {
				JsonObject hud = new JsonObject();
				for (HudElement h : m.huds()) {
					hud.add(h.id, h.toJson());
				}
				obj.add("hud", hud);
			}
			JsonObject data = new JsonObject();
			m.saveData(data);
			if (data.size() > 0) {
				obj.add("data", data);
			}
			modules.add(m.id, obj);
		}
		root.add("modules", modules);
		return root;
	}

	private static void saveAsync() {
		dirty = false;
		String json = GSON.toJson(toJson());
		IO.execute(() -> write(json));
	}

	/** Saves right now on the calling thread (used when the game closes). */
	public static void saveNow() {
		dirty = false;
		write(GSON.toJson(toJson()));
	}

	private static synchronized void write(String json) {
		Path file = path();
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(tmp, json, StandardCharsets.UTF_8);
			// Write to a temp file first, then swap, so a crash never leaves half a file
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			Polychrome.LOGGER.error("Could not save config", e);
		}
	}
}

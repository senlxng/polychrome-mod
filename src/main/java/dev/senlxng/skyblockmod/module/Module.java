package dev.senlxng.skyblockmod.module;

import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.hud.HudElement;
import dev.senlxng.skyblockmod.module.setting.Setting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base class for every feature.
 *
 * <p>To get events, implement a listener interface from {@code module.listener}
 * (e.g. {@code TickListener}). The {@link ModuleManager} only calls modules that are
 * enabled, so a disabled module costs nothing. For things drawn on screen, prefer
 * {@link #addHud} over {@code HudListener}: the player can then move and resize them.
 *
 * <p>Adding a module = one new class + one line in {@link Modules#registerAll()}.
 */
public abstract class Module {
	public final String id;
	public final String name;
	public final String description;
	public final Category category;

	private final List<Setting> settings = new ArrayList<>();
	private final List<Setting> settingsView = Collections.unmodifiableList(settings);
	private final List<HudElement> huds = new ArrayList<>();
	private final List<HudElement> hudsView = Collections.unmodifiableList(huds);
	private boolean enabled;
	/** Position in the manager's list; used for fast per-module arrays (timings, animations). */
	int index = -1;

	protected Module(String id, String name, String description, Category category) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
	}

	/** Registers a setting; call from the constructor. Returns it so you can keep a field. */
	protected final <S extends Setting> S add(S setting) {
		settings.add(setting);
		return setting;
	}

	public final List<Setting> settings() {
		return settingsView;
	}

	/**
	 * Registers a movable HUD element; call from the constructor. It is drawn while the
	 * module is enabled and can be placed in HUD edit mode.
	 */
	protected final <H extends HudElement> H addHud(H element) {
		element.setOwner(this);
		huds.add(element);
		return element;
	}

	public final List<HudElement> huds() {
		return hudsView;
	}

	public final boolean isEnabled() {
		return enabled;
	}

	public final int index() {
		return index;
	}

	/** Turned on the first time the mod runs (before a config exists). */
	public boolean enabledByDefault() {
		return false;
	}

	public final void toggle() {
		setEnabled(!enabled);
	}

	public final void setEnabled(boolean value) {
		if (enabled == value) {
			return;
		}
		enabled = value;
		try {
			if (value) {
				onEnable();
			} else {
				onDisable();
			}
		} catch (Throwable t) {
			ModuleManager.reportFailure(this, t);
		}
		ModuleManager.rebuildActive();
		ConfigManager.markDirty();
	}

	/** Internal, for the config loader: sets the flag without callbacks (they run in ModuleManager.start). */
	public final void setEnabledSilently(boolean value) {
		enabled = value;
	}

	/**
	 * Extra data to keep in the config besides settings (e.g. a list of places). Written under
	 * {@code modules.<id>.data}. Default: nothing.
	 */
	public void saveData(com.google.gson.JsonObject out) {
	}

	/** Reads what {@link #saveData} wrote (an empty object if there was nothing). */
	public void loadData(com.google.gson.JsonObject in) {
	}

	/** Called when turned on. Set up caches here, not in the constructor. */
	protected void onEnable() {
	}

	/** Called when turned off. Drop caches so a disabled module holds no memory. */
	protected void onDisable() {
	}
}

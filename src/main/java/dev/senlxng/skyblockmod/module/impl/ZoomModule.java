package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.utilities.Zoom;
import net.minecraft.client.Minecraft;

/** M11: hold a key to zoom in, scroll to zoom further. The work happens in {@link Zoom}. */
public final class ZoomModule extends Module implements TickListener {
	private static final int KEY_C = 67;

	private final KeySetting key = add(new KeySetting(
			"key", "Zoom key", "Hold to zoom (only when no screen is open)", KEY_C));
	private final NumberSetting level = add(new NumberSetting(
			"level", "Zoom", "How far each press zooms in", 4, 2, 20, 0.5, "×"));
	private final BooleanSetting scroll = add(new BooleanSetting(
			"scroll", "Scroll to change", "While zoomed, the mouse wheel zooms further in or out", true));
	private final BooleanSetting smooth = add(new BooleanSetting(
			"smooth", "Smooth", "Ease in and out instead of jumping", true));
	private final BooleanSetting sensitivity = add(new BooleanSetting(
			"sensitivity", "Slower mouse when zoomed", "Turn slower while zoomed so aiming stays steady", true));

	public ZoomModule() {
		super("zoom", "Zoom", "Hold a key to zoom in, scroll to zoom further", Category.UTILITIES);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		Zoom.reset();
		copySettings();
		Zoom.enabled = true;
	}

	@Override
	protected void onDisable() {
		Zoom.enabled = false;
		Zoom.reset();
	}

	@Override
	public void onTick(Minecraft mc) {
		copySettings(); // cheap field copies; the mixins read them every frame
	}

	private void copySettings() {
		Zoom.key = key.get();
		Zoom.defaultZoom = level.get();
		Zoom.scrollToChange = scroll.get();
		Zoom.smooth = smooth.get();
		Zoom.lowerSensitivity = sensitivity.get();
	}
}

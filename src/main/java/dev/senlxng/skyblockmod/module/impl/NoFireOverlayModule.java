package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.utilities.NoFire;

/**
 * No Fire Overlay (0.5.21): no flames over your screen while you burn (lava, fire, Blazes, Kuudra...).
 * Only the picture on your own screen is hidden; the work is done by {@code ScreenEffectRendererMixin}.
 */
public final class NoFireOverlayModule extends Module {
	public NoFireOverlayModule() {
		super("no_fire_overlay", "No Fire Overlay", "No flames over your screen while you're burning", Category.VISUALS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		NoFire.on = true;
	}

	@Override
	protected void onDisable() {
		NoFire.on = false;
	}
}

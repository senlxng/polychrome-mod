package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.mining.MiningState;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.utilities.HideSnow;
import net.minecraft.client.Minecraft;

/**
 * Hide Snow: no falling snow and no snow particles (the Dwarven Base Camp and Glacite Tunnels
 * snow, Jerry's Workshop, ...). Two parts, each a setting: the weather snow, and the snow-type
 * particles the server sends (snowflake, snowball poof, white ash). Optionally only on the
 * mining islands. The work is done by two mixins reading {@link HideSnow}.
 */
public final class HideSnowModule extends Module implements TickListener {
	private final BooleanSetting weather = add(new BooleanSetting(
			"weather", "Falling snow", "Hide the falling snow (rain still shows)", true));
	private final BooleanSetting particles = add(new BooleanSetting(
			"particles", "Snow particles", "Hide snowflake, snowball and white ash particles", true));
	private final BooleanSetting miningOnly = add(new BooleanSetting(
			"mining_only", "Only while mining", "Only in the Dwarven Mines, Glacite Tunnels, Crystal Hollows and Mineshafts", false));

	private boolean testMode;

	public HideSnowModule() {
		super("hide_snow", "Hide Snow", "No falling snow or snow particles (Base Camp, Glacite Tunnels, Jerry's Workshop)",
				Category.VISUALS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		HideSnow.weather = false;
		HideSnow.particles = false;
	}

	@Override
	public void onTick(Minecraft mc) {
		boolean here = !miningOnly.get() || MiningState.onMiningIsland() || testMode;
		HideSnow.weather = here && weather.get();
		HideSnow.particles = here && particles.get();
	}

	public void setTestMode(boolean v) {
		testMode = v;
	}
}

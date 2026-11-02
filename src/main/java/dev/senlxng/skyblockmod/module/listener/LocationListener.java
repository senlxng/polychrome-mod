package dev.senlxng.skyblockmod.module.listener;

import dev.senlxng.skyblockmod.skyblock.Island;

/** Called when the player changes island (including joining or leaving SkyBlock). */
public interface LocationListener {
	void onLocationChange(Island from, Island to);
}

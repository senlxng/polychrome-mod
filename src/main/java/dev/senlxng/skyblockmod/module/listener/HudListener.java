package dev.senlxng.skyblockmod.module.listener;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Implement on a module to draw on the HUD every frame while enabled. Keep it allocation-free. */
public interface HudListener {
	void onHud(GuiGraphicsExtractor g, DeltaTracker delta);
}

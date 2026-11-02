package dev.senlxng.skyblockmod.module.listener;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Called after a screen is opened or resized. Register per-screen Fabric events
 * ({@code ScreenEvents.afterExtract(screen)} etc.) here; Fabric clears them on every init.
 */
public interface ScreenListener {
	void onScreenInit(Minecraft mc, Screen screen, int width, int height);
}

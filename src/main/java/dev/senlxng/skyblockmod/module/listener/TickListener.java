package dev.senlxng.skyblockmod.module.listener;

import net.minecraft.client.Minecraft;

/** Implement on a module to get called at the end of every client tick (20x per second) while enabled. */
public interface TickListener {
	void onTick(Minecraft mc);
}

package dev.senlxng.skyblockmod.module.listener;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;

/**
 * Draws things in the 3D world. Use depth-tested render types only (e.g. lines, normal text):
 * Polychrome never draws anything that can be seen through blocks.
 */
public interface WorldRenderListener {
	void onWorldRender(LevelRenderContext context);
}

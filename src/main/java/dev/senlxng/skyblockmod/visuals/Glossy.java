package dev.senlxng.skyblockmod.visuals;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import dev.senlxng.skyblockmod.Polychrome;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;

/**
 * Glossy Look: runs {@code post_effect/glossy_*.json} (shader {@code post/glossy.fsh}) right
 * after the world is drawn and before Minecraft clears the depth buffer for your hand. That's
 * the one moment the effect can still see how far away each pixel is, which it needs to work
 * out which way surfaces face and what they reflect. Called from {@code GameRendererMixin};
 * off = one null check per frame.
 */
public final class Glossy {
	/** The effect to run (null = off). Set by the module. */
	public static volatile Identifier effect;

	/** Frames the effect ran (smoke test). */
	public static int framesProcessed;
	private static boolean failed;

	private Glossy() {
	}

	public static void process(Minecraft mc, GraphicsResourceAllocator pool) {
		Identifier id = effect;
		if (id == null || failed) {
			return;
		}
		try {
			PostChain chain = mc.getShaderManager().getPostChain(id, LevelTargetBundle.MAIN_TARGETS);
			if (chain != null) {
				chain.process(mc.gameRenderer.mainRenderTarget(), pool);
				framesProcessed++;
			}
		} catch (Throwable t) {
			failed = true; // never crash the game over a look
			Polychrome.LOGGER.warn("The Glossy Look effect failed; turning it off until restart", t);
		}
	}
}

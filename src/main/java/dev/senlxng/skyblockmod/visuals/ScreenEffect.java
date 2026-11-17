package dev.senlxng.skyblockmod.visuals;

import dev.senlxng.skyblockmod.Polychrome;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Minecraft has one full-screen effect slot (the one spectator mob views use). Polychrome's
 * effects ask for it here (Focus Mode today). An effect that isn't ours (e.g. spectating a
 * creeper) is never replaced.
 */
public final class ScreenEffect {
	/** What each feature wants right now (null = nothing). Set by the modules. */
	public static Identifier focus;

	private static final MethodHandle SET_EFFECT = findSetEffect();

	private ScreenEffect() {
	}

	/** Puts the wanted effect in the slot (cheap when nothing changes; call once a tick). */
	public static void apply(Minecraft mc) {
		if (mc.level == null) {
			return;
		}
		GameRenderer gr = mc.gameRenderer;
		Identifier current = gr.currentPostEffect();
		Identifier wanted = focus;
		if (wanted == null ? current == null : wanted.equals(current)) {
			return;
		}
		if (current != null && !"polychrome".equals(current.getNamespace())) {
			return; // someone else's effect: leave it
		}
		if (wanted == null) {
			gr.clearPostEffect();
		} else if (SET_EFFECT != null) {
			try {
				SET_EFFECT.invoke(gr, wanted);
			} catch (Throwable t) {
				Polychrome.LOGGER.warn("Couldn't turn on screen effect {}", wanted, t);
			}
		}
	}

	public static boolean showing(Minecraft mc, Identifier id) {
		return id != null && id.equals(mc.gameRenderer.currentPostEffect());
	}

	private static MethodHandle findSetEffect() {
		try {
			MethodHandles.Lookup l = MethodHandles.privateLookupIn(GameRenderer.class, MethodHandles.lookup());
			return l.findVirtual(GameRenderer.class, "setPostEffect", MethodType.methodType(void.class, Identifier.class));
		} catch (ReflectiveOperationException | RuntimeException e) {
			Polychrome.LOGGER.warn("Screen effects aren't available; Focus Mode's gloss is off", e);
			return null;
		}
	}
}

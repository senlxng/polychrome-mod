package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.ui.MenuScreen;
import dev.senlxng.skyblockmod.utilities.GuiScale;
import net.minecraft.client.Minecraft;

/**
 * GUI Scale (0.5.17): any GUI scale in half steps (1, 1.5, 2, 2.5, ...), not only the whole ones
 * Minecraft's Video Settings offer. While on it replaces Minecraft's GUI scale. A change is put in
 * when the Polychrome menu closes (resizing under the slider would move it while you drag).
 */
public final class GuiScaleModule extends Module implements TickListener {
	private final NumberSetting scale = add(new NumberSetting(
			"scale", "GUI scale", "Size of menus and the HUD, in half steps (put in when you close this menu)",
			2.5, 1, 6, 0.5, "x"));

	public GuiScaleModule() {
		super("gui_scale", "GUI Scale", "GUI scale in half steps, like 2.5 (Minecraft only has whole ones)",
				Category.GENERAL);
	}

	@Override
	protected void onDisable() {
		GuiScale.wanted = 0;
		resize(Minecraft.getInstance());
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.gui.screen() instanceof MenuScreen) {
			return;
		}
		double want = scale.get();
		if (want != GuiScale.wanted) {
			GuiScale.wanted = want;
			resize(mc);
		}
	}

	private static void resize(Minecraft mc) {
		if (mc.getWindow() != null) {
			mc.resizeGui();
		}
	}

	/** Smoke test: pick a scale. */
	public void setScaleForTest(double v) {
		scale.set(v);
	}

	/** Smoke test: the scale in use. */
	public static double appliedForTest() {
		return GuiScale.applied;
	}
}

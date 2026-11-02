package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.mining.FossilSolver;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.ContainerAccess;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Fossil Excavator helper (Glacite Mineshaft): outlines the best cell to dig next in green
 * (next to fossil pieces you found; a spread-out pattern before that). It only marks a
 * cell, you click. A best guess: the exact fossil shapes aren't built in.
 */
public final class FossilModule extends Module implements ScreenListener {
	private final ColorSetting color = add(new ColorSetting(
			"color", "Colour", "Colour of the suggested cell", 0xFF50FF78));

	private final int[] grid = new int[FossilSolver.W * FossilSolver.H];
	private final int[] slotOf = new int[FossilSolver.W * FossilSolver.H];
	private int lastBest = -1;

	public FossilModule() {
		super("fossil", "Fossil Helper", "Marks a good next cell in the Fossil Excavator (you click)", Category.MINING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		if (screen instanceof AbstractContainerScreen<?> cs && TextUtil.clean(screen.getTitle().getString()).contains("Fossil")) {
			ScreenEvents.afterExtract(screen).register((s, g, mx, my, pt) -> render(cs, g));
		}
	}

	/** Reads the 9×6 grid; returns the suggested cell index or -1 (also used by the smoke test). */
	public int solve(AbstractContainerScreen<?> screen) {
		List<Slot> slots = screen.getMenu().slots;
		int cells = 0;
		for (Slot slot : slots) {
			if (slot.container instanceof Inventory || cells >= grid.length) {
				continue;
			}
			ItemStack st = slot.getItem();
			String name = st.isEmpty() ? "" : TextUtil.clean(st.getHoverName().getString());
			grid[cells] = name.contains("Fossil") ? FossilSolver.FOSSIL
					: name.contains("Dirt") ? FossilSolver.UNKNOWN : FossilSolver.EMPTY;
			slotOf[cells] = slots.indexOf(slot);
			cells++;
		}
		if (cells < grid.length) {
			return -1; // not the excavator grid
		}
		lastBest = FossilSolver.best(grid);
		return lastBest;
	}

	private void render(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g) {
		if (!isEnabled()) {
			return;
		}
		int best = solve(screen);
		if (best < 0) {
			return;
		}
		Slot slot = screen.getMenu().slots.get(slotOf[best]);
		int x = ContainerAccess.leftPos(screen) + slot.x;
		int y = ContainerAccess.topPos(screen) + slot.y;
		int c = color.get() | 0xFF000000;
		g.fill(x, y, x + 16, y + 16, (c & 0xFFFFFF) | 0x60000000);
		g.outline(x - 1, y - 1, 18, 18, c);
	}
}

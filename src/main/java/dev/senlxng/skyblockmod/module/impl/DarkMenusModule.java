package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.visuals.DarkMenus;
import net.minecraft.client.Minecraft;

/**
 * Dark Menus (0.5.17): every container menu (chests, ender chest, backpacks, your inventory,
 * furnace, ...) in a dark colour with light titles. Instant, works with resource packs.
 */
public final class DarkMenusModule extends Module implements TickListener {
	private final ColorSetting color = add(new ColorSetting(
			"color", "Menu colour", "The menu background colour (edges and slots follow it)", 0xFF2E2E2E));
	private int ticks;

	public DarkMenusModule() {
		super("dark_menus", "Dark Menus", "Dark mode for every container menu: chests, ender chest, backpacks, inventory",
				Category.VISUALS);
	}

	@Override
	protected void onDisable() {
		DarkMenus.apply(Minecraft.getInstance(), false, 0);
	}

	@Override
	public void onTick(Minecraft mc) {
		int base = color.get() | 0xFF000000;
		// Every tick for a colour change; the reload check (a texture lookup) once a second
		if ((++ticks % 20 == 0 || base != last) && !DarkMenus.upToDate(mc, true, base)) {
			DarkMenus.apply(mc, true, base);
		}
		last = base;
	}

	private int last;
}

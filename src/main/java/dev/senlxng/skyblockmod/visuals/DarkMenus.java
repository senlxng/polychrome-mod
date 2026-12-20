package dev.senlxng.skyblockmod.visuals;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import dev.senlxng.skyblockmod.QuietLog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Dark Menus' painter (0.5.17): repaints the menu pictures (chest, inventory, furnace, ...) on the
 * GPU with {@link DarkPalette}, straight from the active resource pack's pictures, so the change
 * is instant and nothing reloads. Off = the real pictures written back. After a resource reload
 * the textures are new and get painted again. Titles become light ({@code ContainerLabelsMixin}).
 */
public final class DarkMenus {
	private static final String[] NAMES = {
			"generic_54", "inventory", "crafting_table", "furnace", "blast_furnace", "smoker", "dispenser",
			"hopper", "shulker_box", "anvil", "enchanting_table", "brewing_stand", "beacon", "grindstone",
			"smithing", "stonecutter", "loom", "cartography_table", "villager", "horse", "crafter"};
	private static final Identifier[] IDS = new Identifier[NAMES.length];

	static {
		for (int i = 0; i < NAMES.length; i++) {
			IDS[i] = Identifier.withDefaultNamespace("textures/gui/container/" + NAMES[i] + ".png");
		}
	}

	/** Read by the label mixin: titles light while on. */
	public static volatile boolean on;
	/** What's painted right now: texture -> its GPU texture when painted. */
	private static final Map<Identifier, GpuTexture> painted = new HashMap<>();
	private static int paintedBase;

	private DarkMenus() {
	}

	/** True when every menu picture already shows {@code dark}/{@code base}. Main thread. */
	public static boolean upToDate(Minecraft mc, boolean dark, int base) {
		if (!dark) {
			return painted.isEmpty();
		}
		if (base != paintedBase || painted.size() != IDS.length) {
			return false;
		}
		// A resource reload makes new textures: check the chest one (the one Hypixel uses)
		AbstractTexture t = mc.getTextureManager().getTexture(IDS[0]);
		return t.getTexture() == painted.get(IDS[0]);
	}

	/** Paints (dark) or restores (not dark) every menu picture. Main thread, outside rendering. */
	public static void apply(Minecraft mc, boolean dark, int base) {
		on = dark;
		try {
			CommandEncoder enc = RenderSystem.getDevice().createCommandEncoder();
			for (Identifier id : IDS) {
				AbstractTexture t = mc.getTextureManager().getTexture(id);
				GpuTexture gpu = t.getTexture();
				if (gpu == null) {
					continue;
				}
				GpuTexture was = painted.get(id);
				if (!dark && was != gpu) {
					continue; // never painted, or a reload already brought the real picture back
				}
				write(mc, enc, id, gpu, dark, base);
			}
		} catch (RuntimeException e) {
			QuietLog.warnOnce("darkmenus", "Dark Menus couldn't repaint the menus", e);
		}
		paintedBase = base;
		if (!dark) {
			painted.clear();
		}
	}

	private static void write(Minecraft mc, CommandEncoder enc, Identifier id, GpuTexture gpu, boolean dark, int base) {
		try (InputStream in = mc.getResourceManager().open(id); NativeImage img = NativeImage.read(in)) {
			if (img.getWidth() != gpu.getWidth(0) || img.getHeight() != gpu.getHeight(0)) {
				return;
			}
			if (dark) {
				for (int y = 0; y < img.getHeight(); y++) {
					for (int x = 0; x < img.getWidth(); x++) {
						img.setPixel(x, y, DarkPalette.recolor(img.getPixel(x, y), base));
					}
				}
			}
			enc.writeToTexture(gpu, img, 0, 0, 0, 0);
			if (dark) {
				painted.put(id, gpu);
			}
		} catch (Exception e) {
			QuietLog.warnOnce("darkmenus-" + id, "Dark Menus couldn't read " + id, e);
		}
	}

	/** Smoke test: how many menu pictures are dark now. */
	public static int paintedCount() {
		return painted.size();
	}
}

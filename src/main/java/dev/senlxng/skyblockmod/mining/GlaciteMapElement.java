package dev.senlxng.skyblockmod.mining;

import dev.senlxng.skyblockmod.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * The Glacite Map on the HUD: a square picture of the ores and gemstones around you (north up,
 * you in the middle as an arrow), with a colour legend under it. The picture is a texture the
 * module redraws a few times a second; this only draws it.
 */
public final class GlaciteMapElement extends HudElement {
	public static final int PX = 128;
	private static final OreKind[] LEGEND = {OreKind.ONYX, OreKind.AQUAMARINE, OreKind.CITRINE, OreKind.PERIDOT,
			OreKind.GLACITE, OreKind.TUNGSTEN, OreKind.UMBER, OreKind.MITHRIL};
	private static final int LEGEND_ROWS = (LEGEND.length + 1) / 2;

	/** The texture to draw, null until the module made it. */
	public Identifier texture;
	public boolean active;
	/** How many ore columns the map knows (0 = nothing seen yet: a hint is shown). */
	public int known;
	public String title = "Glacite Map";

	public GlaciteMapElement() {
		super("glacite_map", "Glacite Map", 1f, 0.35f);
	}

	@Override
	public boolean hasContent() {
		return active && texture != null;
	}

	@Override
	public int width(boolean preview) {
		return PX + 4;
	}

	@Override
	public int height(boolean preview) {
		return 12 + PX + 4 + LEGEND_ROWS * 10 + 2;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, boolean preview) {
		int w = width(preview);
		int h = height(preview);
		g.fill(0, 0, w, h, 0xAA000000);
		g.text(font, title, 3, 2, 0xFFFFFFFF, true);
		int top = 12;
		g.fill(2, top, 2 + PX, top + PX, 0x66202830);
		if (texture != null && !preview) {
			g.blit(RenderPipelines.GUI_TEXTURED, texture, 2, top, 0, 0, PX, PX, PX, PX);
		}
		if (!preview && known == 0) {
			// Empty at first: say how it works instead of showing a blank box
			g.centeredText(font, "Walk through the tunnels:", 2 + PX / 2, top + 36, 0xFFDDDDDD);
			g.centeredText(font, "the ores you look at", 2 + PX / 2, top + 48, 0xFFDDDDDD);
			g.centeredText(font, "show up here.", 2 + PX / 2, top + 60, 0xFFDDDDDD);
		}
		// You, in the middle, pointing where you look (north is up)
		Minecraft mc = Minecraft.getInstance();
		float yaw = mc.player == null || preview ? 180 : mc.player.getViewYRot(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(2 + PX / 2f, top + PX / 2f);
		pose.rotate((float) Math.toRadians(yaw + 180));
		g.fill(-1, -4, 1, -2, 0xFFFFFFFF);
		g.fill(-2, -2, 2, 1, 0xFFFFFFFF);
		g.fill(-3, 1, -1, 3, 0xFFFFFFFF);
		g.fill(1, 1, 3, 3, 0xFFFFFFFF);
		pose.popMatrix();
		g.text(font, "N", 2 + PX / 2 - 2, top + 1, 0xFFAAAAAA, true);
		// Legend: two columns
		int ly = top + PX + 4;
		for (int i = 0; i < LEGEND.length; i++) {
			int x = 3 + (i % 2) * (PX / 2);
			int y = ly + (i / 2) * 10;
			g.fill(x, y + 1, x + 6, y + 7, LEGEND[i].color);
			g.text(font, LEGEND[i].label, x + 9, y, 0xFFDDDDDD, false);
		}
		g.text(font, known + " ores", w - 3 - font.width(known + " ores"), 2, 0xFFAAAAAA, false);
	}
}

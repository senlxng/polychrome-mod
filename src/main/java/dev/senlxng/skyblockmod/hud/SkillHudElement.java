package dev.senlxng.skyblockmod.hud;

import dev.senlxng.skyblockmod.ui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Skill box: name + level and percent on top, a progress bar, then XP and XP/hour lines.
 *
 * <pre>
 * Farming 42                45.2%
 * ▬▬▬▬▬▬▬▬▬▬▬▬────────────────
 * 512,000 / 1.5M XP
 * 84.2k XP/h · 11m 40s to 43
 * 3h 05m to 50            (only while XP comes in)
 * </pre>
 *
 * The owning module fills the public fields from a tick and calls {@link #update}.
 */
public final class SkillHudElement extends HudElement {
	private static final int PAD = 4;
	private static final int MIN_WIDTH = 140;
	private static final int LINE_H = 10;
	private static final int BAR_H = 2;

	private static final String P_TITLE = "Farming 42";
	private static final String P_RIGHT = "45.2%";
	private static final String P_LINE2 = "512,000 / 1.5M XP";
	private static final String P_LINE3 = "84.2k XP/h  ·  11m 40s to 43";
	private static final String P_LINE4 = "3h 05m to 50";
	private static final float P_FRACTION = 0.452f;

	public String title = "";
	public String right = "";
	public String line2 = "";
	public String line3 = "";
	/** Time to the next multiple of 10; empty hides the line. */
	public String line4 = "";
	/** 0..1, or NaN for no bar. */
	public float fraction = Float.NaN;
	public boolean showBar = true;
	public boolean visible;
	public int backgroundAlpha = 160;
	public int accent = Theme.ACCENT;

	private int width = MIN_WIDTH;
	private int previewWidth = -1;

	public SkillHudElement(String id, String name, float defaultX, float defaultY) {
		super(id, name, defaultX, defaultY);
	}

	/** Recomputes the width after the fields changed. Call from a tick. */
	public void update(Font font) {
		width = measure(font, title, right, line2, line3, line4);
		if (previewWidth < 0) {
			previewWidth = measure(font, P_TITLE, P_RIGHT, P_LINE2, P_LINE3, P_LINE4);
		}
	}

	private static int measure(Font font, String title, String right, String l2, String l3, String l4) {
		int top = font.width(title) + (right.isEmpty() ? 0 : 12 + font.width(right));
		int w = Math.max(top, Math.max(font.width(l2), Math.max(font.width(l3), font.width(l4))));
		return Math.max(MIN_WIDTH, w + PAD * 2 + 2);
	}

	public void clear() {
		visible = false;
		title = right = line2 = line3 = line4 = "";
		fraction = Float.NaN;
	}

	@Override
	public boolean hasContent() {
		return visible;
	}

	/** True once text has been set (and not cleared since). */
	public boolean hasText() {
		return !title.isEmpty();
	}

	@Override
	public int width(boolean preview) {
		return preview ? Math.max(MIN_WIDTH, previewWidth) : width;
	}

	@Override
	public int height(boolean preview) {
		int lines = preview || !line4.isEmpty() ? 4 : 3;
		int h = PAD + LINE_H * lines + PAD - 1;
		return showBar ? h + BAR_H + 4 : h;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, boolean preview) {
		String t = preview ? P_TITLE : title;
		String r = preview ? P_RIGHT : right;
		String l2 = preview ? P_LINE2 : line2;
		String l3 = preview ? P_LINE3 : line3;
		String l4 = preview ? P_LINE4 : line4;
		float f = preview ? P_FRACTION : fraction;
		int w = width(preview);
		int h = height(preview);

		g.fill(0, 0, w, h, backgroundAlpha << 24);
		g.fill(0, 0, 2, h, accent);
		int x = PAD + 2;
		int y = PAD;
		g.text(font, t, x, y, Theme.TEXT, true);
		if (!r.isEmpty()) {
			g.text(font, r, w - PAD - font.width(r), y, Theme.TEXT_DIM, true);
		}
		y += LINE_H + 1;
		if (showBar) {
			int barW = w - x - PAD;
			g.fill(x, y, x + barW, y + BAR_H, 0xFF3A3A3A);
			if (f > 0) {
				g.fill(x, y, x + Math.round(barW * Math.min(1f, f)), y + BAR_H, accent);
			}
			y += BAR_H + 4;
		}
		g.text(font, l2, x, y, Theme.TEXT_DIM, true);
		g.text(font, l3, x, y + LINE_H, Theme.TEXT_DIM, true);
		if (!l4.isEmpty()) {
			g.text(font, l4, x, y + LINE_H * 2, accent, true);
		}
	}
}

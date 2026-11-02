package dev.senlxng.skyblockmod.hud;

import dev.senlxng.skyblockmod.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A HUD box like {@link TextBoxElement} where any line can carry a progress bar under it:
 *
 * <pre>
 * Farming · Wheat
 * Crops 1.2M/h · +45.3k
 * Milestone 24: 45%            2h 10m
 * ▬▬▬▬▬▬▬▬▬──────────────
 * </pre>
 *
 * The owning module fills lines from a tick ({@link #begin}, {@link #line}, {@link #bar},
 * {@link #end}); drawing only reads the arrays.
 */
public class BarBoxElement extends HudElement {
	private static final int PAD = 4;
	private static final int LINE_H = 10;
	private static final int BAR_H = 2;
	private static final int BAR_GAP = 4;
	private static final int MAX = 16;
	private static final int MIN_WIDTH = 120;

	private final String[] left = new String[MAX];
	private final String[] right = new String[MAX];
	private final float[] fraction = new float[MAX];
	private int count;
	private int width = MIN_WIDTH;
	private int height;
	private final String[] preview;
	private int previewWidth = -1;

	// Being built
	private final String[] nLeft = new String[MAX];
	private final String[] nRight = new String[MAX];
	private final float[] nFraction = new float[MAX];
	private int n;

	public int backgroundAlpha = 160;
	public int accent = Theme.ACCENT;

	public BarBoxElement(String id, String name, float defaultX, float defaultY, String... previewLines) {
		super(id, name, defaultX, defaultY);
		this.preview = previewLines;
	}

	public final void begin() {
		n = 0;
	}

	/** A text line, with optional right-aligned text (null for none). */
	public final void line(String text, String rightText) {
		if (n < MAX) {
			nLeft[n] = text;
			nRight[n] = rightText;
			nFraction[n] = Float.NaN;
			n++;
		}
	}

	/** A text line with a bar under it; {@code f} 0..1. */
	public final void bar(String text, String rightText, double f) {
		if (n < MAX) {
			nLeft[n] = text;
			nRight[n] = rightText;
			nFraction[n] = (float) Math.max(0, Math.min(1, Double.isNaN(f) ? 0 : f));
			n++;
		}
	}

	/** Swaps the built lines in and measures them. */
	public final void end(Font font) {
		int w = 0;
		int h = PAD * 2 - 1;
		for (int i = 0; i < n; i++) {
			left[i] = nLeft[i];
			right[i] = nRight[i];
			fraction[i] = nFraction[i];
			int lw = font.width(left[i]) + (right[i] == null ? 0 : 10 + font.width(right[i]));
			w = Math.max(w, lw);
			h += LINE_H + (Float.isNaN(fraction[i]) ? 0 : BAR_H + BAR_GAP - 2);
		}
		for (int i = n; i < count; i++) {
			left[i] = null;
			right[i] = null;
		}
		count = n;
		width = Math.max(MIN_WIDTH, w + PAD * 2 + 2);
		height = h;
	}

	public final void clear() {
		count = 0;
	}

	@Override
	public boolean hasContent() {
		return count > 0;
	}

	@Override
	public int width(boolean preview) {
		if (preview) {
			if (previewWidth < 0) {
				Font font = Minecraft.getInstance().font;
				int w = 0;
				for (String s : this.preview) {
					w = Math.max(w, font.width(s));
				}
				previewWidth = Math.max(MIN_WIDTH, w + PAD * 2 + 2);
			}
			return previewWidth;
		}
		return width;
	}

	@Override
	public int height(boolean preview) {
		return preview ? Math.max(1, this.preview.length) * LINE_H + PAD * 2 - 1 : height;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, boolean isPreview) {
		int w = width(isPreview);
		int h = height(isPreview);
		g.fill(0, 0, w, h, backgroundAlpha << 24);
		g.fill(0, 0, 2, h, accent);
		int x = PAD + 2;
		if (isPreview) {
			for (int i = 0; i < preview.length; i++) {
				g.text(font, preview[i], x, PAD + i * LINE_H, i == 0 ? Theme.TEXT : Theme.TEXT_DIM, true);
			}
			return;
		}
		int y = PAD;
		for (int i = 0; i < count; i++) {
			g.text(font, left[i], x, y, i == 0 ? Theme.TEXT : Theme.TEXT_DIM, true);
			if (right[i] != null) {
				g.text(font, right[i], w - PAD - font.width(right[i]), y, Theme.TEXT_DIM, true);
			}
			y += LINE_H;
			if (!Float.isNaN(fraction[i])) {
				int barW = w - x - PAD;
				g.fill(x, y - 1, x + barW, y - 1 + BAR_H, 0xFF3A3A3A);
				if (fraction[i] > 0) {
					g.fill(x, y - 1, x + Math.round(barW * fraction[i]), y - 1 + BAR_H, accent);
				}
				y += BAR_H + BAR_GAP - 2;
			}
		}
	}

	/** Line texts (smoke test). */
	public final String lineText(int i) {
		return i < count ? left[i] + (right[i] == null ? "" : " | " + right[i]) : "";
	}

	public final int lineCount() {
		return count;
	}
}

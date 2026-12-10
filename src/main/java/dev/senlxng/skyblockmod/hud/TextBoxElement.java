package dev.senlxng.skyblockmod.hud;

import dev.senlxng.skyblockmod.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Arrays;

/**
 * A HUD box with lines of text: dark background, accent bar on the left, first line white
 * and the rest grey (see docs/STYLE.md). Set the lines from a tick with {@link #setLines};
 * drawing only reads the cached array.
 */
public class TextBoxElement extends HudElement {
	private static final int PAD = 4;
	private static final int LINE_H = 10;
	private static final int MAX_LINES = 32;

	private final String[] lines = new String[MAX_LINES];
	private int lineCount;
	private int textWidth;
	private final String[] previewLines;
	private int previewWidth = -1;

	/** Background alpha 0..255 and accent colour; the owning module can change them. */
	public int backgroundAlpha = 160;
	public int accent = Theme.ACCENT;

	/** @param previewLines shown in edit mode while there's nothing live to show */
	public TextBoxElement(String id, String name, float defaultX, float defaultY, String... previewLines) {
		super(id, name, defaultX, defaultY);
		this.previewLines = previewLines;
	}

	/** Copies {@code count} lines from {@code src}. Call from a tick, not every frame. */
	public final void setLines(String[] src, int count, Font font) {
		int n = Math.min(count, MAX_LINES);
		int w = 0;
		for (int i = 0; i < n; i++) {
			lines[i] = src[i];
			w = Math.max(w, font.width(src[i]));
		}
		for (int i = n; i < lineCount; i++) {
			lines[i] = null;
		}
		lineCount = n;
		textWidth = w;
	}

	public final void clear() {
		Arrays.fill(lines, null);
		lineCount = 0;
	}

	@Override
	public boolean hasContent() {
		return lineCount > 0;
	}

	/** Line i as shown, "" if there's no such line (smoke test). */
	public final String lineForTest(int i) {
		return i >= 0 && i < lineCount && lines[i] != null ? lines[i] : "";
	}

	public final int lineCountForTest() {
		return lineCount;
	}

	@Override
	public int width(boolean preview) {
		return (preview ? previewWidth() : textWidth) + PAD * 2;
	}

	@Override
	public int height(boolean preview) {
		int n = preview ? previewLines.length : lineCount;
		return Math.max(1, n) * LINE_H + PAD * 2 - 1;
	}

	private int previewWidth() {
		if (previewWidth < 0) {
			Font font = Minecraft.getInstance().font;
			int w = 0;
			for (String s : previewLines) {
				w = Math.max(w, font.width(s));
			}
			previewWidth = w;
		}
		return previewWidth;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, boolean preview) {
		String[] src = preview ? previewLines : lines;
		int n = preview ? previewLines.length : lineCount;
		int w = width(preview);
		int h = height(preview);
		g.fill(0, 0, w, h, backgroundAlpha << 24);
		g.fill(0, 0, 2, h, accent);
		for (int i = 0; i < n; i++) {
			if (preview || !drawLine(g, font, i, PAD, PAD + i * LINE_H)) {
				g.text(font, src[i], PAD, PAD + i * LINE_H, i == 0 ? Theme.TEXT : Theme.TEXT_DIM, true);
			}
		}
	}

	/** A subclass may draw line i itself (e.g. animated); return true if it did. */
	protected boolean drawLine(GuiGraphicsExtractor g, Font font, int line, int x, int y) {
		return false;
	}
}

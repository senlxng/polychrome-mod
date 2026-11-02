package dev.senlxng.skyblockmod.bossbar;

import dev.senlxng.skyblockmod.hud.HudElement;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Up to {@link #MAX} boss bars stacked: a label line ("Revenant Horror  1.2M / 2M ❤") over
 * a slim bar. The module fills it from a tick with {@link #set}; drawing only reads arrays.
 */
public final class BossBarElement extends HudElement {
	public static final int MAX = 4;
	private static final int BAR_H = 5;
	private static final int ROW = 10 + BAR_H + 4; // label + bar + gap

	private final String[] labels = new String[MAX];
	private final int[] labelWidths = new int[MAX];
	private final float[] progress = new float[MAX];
	private final int[] colors = new int[MAX];
	private int count;
	/** Bar width in GUI pixels; the module sets it from its setting. */
	public int barWidth = 182;

	public BossBarElement() {
		super("boss_bar", "Boss Bar", 0.5f, 0.01f);
	}

	/** Sets bar {@code i}. Call from a tick. */
	public void set(int i, String label, float value, int color, Font font) {
		if (!label.equals(labels[i])) {
			labels[i] = label;
			labelWidths[i] = font.width(label);
		}
		progress[i] = Math.max(0, Math.min(1, value));
		colors[i] = color;
	}

	public void setCount(int n) {
		for (int i = n; i < count; i++) {
			labels[i] = null;
		}
		count = Math.min(n, MAX);
	}

	public int count() {
		return count;
	}

	@Override
	public boolean hasContent() {
		return count > 0;
	}

	@Override
	public int width(boolean preview) {
		return barWidth;
	}

	@Override
	public int height(boolean preview) {
		return Math.max(1, preview ? 1 : count) * ROW - 4;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, boolean preview) {
		if (preview) {
			drawBar(g, font, 0, "§cRevenant Horror  §f1.2M§7 / 2M ❤", -1, 0.6f, 0xFFFF5555);
			return;
		}
		for (int i = 0; i < count; i++) {
			drawBar(g, font, i * ROW, labels[i], labelWidths[i], progress[i], colors[i]);
		}
	}

	private void drawBar(GuiGraphicsExtractor g, Font font, int y, String label, int labelWidth, float p, int color) {
		int w = barWidth;
		int lw = labelWidth >= 0 ? labelWidth : font.width(label);
		g.text(font, label, (w - lw) / 2, y, 0xFFFFFFFF, true);
		int by = y + 10;
		g.fill(0, by, w, by + BAR_H, 0xB0000000);                     // track
		int fw = Math.round((w - 2) * p);
		if (fw > 0) {
			g.fill(1, by + 1, 1 + fw, by + BAR_H - 1, color | 0xFF000000); // fill
			g.fill(1, by + 1, 1 + fw, by + 2, 0x40FFFFFF);             // soft highlight on top
		}
		g.outline(0, by, w, BAR_H, 0x50FFFFFF);
	}
}

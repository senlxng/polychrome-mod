package dev.senlxng.skyblockmod.ui;

import dev.senlxng.skyblockmod.QuietLog;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * {@code /polychrome guide}: two guides in one screen, "Using Polychrome" (what each part of
 * the mod does and how to use it) and "SkyBlock guide" (how the game works and what to do at
 * each stage). Chapters on the left, the text on the right; scroll with the wheel. The text
 * lives in {@code assets/polychrome/guide.txt}: "== Tab", "# Chapter", "- bullet", blank line.
 */
public final class GuideScreen extends Screen {
	private record Chapter(String title, List<String> lines) {
	}

	private record Tab(String title, List<Chapter> chapters) {
	}

	private static List<Tab> tabs;
	private static int tabIndex;
	private static int chapterIndex;

	private int px;
	private int py;
	private int pw;
	private int ph;
	private int listW;
	private float scroll;
	private final List<FormattedCharSequence> wrapped = new ArrayList<>();
	private final List<Integer> wrappedColor = new ArrayList<>();
	private int wrappedFor = -1;

	public GuideScreen(int tab) {
		super(Component.literal("Polychrome guide"));
		load();
		if (tab >= 0 && tab < tabs.size() && tab != tabIndex) {
			tabIndex = tab;
			chapterIndex = 0;
		}
	}

	/** Reads the guide text once. */
	static synchronized List<Tab> load() {
		if (tabs != null) {
			return tabs;
		}
		List<Tab> out = new ArrayList<>();
		try (InputStream in = GuideScreen.class.getResourceAsStream("/assets/polychrome/guide.txt")) {
			if (in != null) {
				BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
				Tab tab = null;
				Chapter ch = null;
				for (String line; (line = r.readLine()) != null; ) {
					if (line.startsWith("== ")) {
						tab = new Tab(line.substring(3).trim(), new ArrayList<>());
						out.add(tab);
						ch = null;
					} else if (line.startsWith("# ") && tab != null) {
						ch = new Chapter(line.substring(2).trim(), new ArrayList<>());
						tab.chapters().add(ch);
					} else if (ch != null) {
						ch.lines().add(line);
					}
				}
			}
		} catch (Exception e) {
			QuietLog.warnOnce("guide", "Could not read the guide", e);
		}
		if (out.isEmpty()) {
			List<Chapter> c = new ArrayList<>();
			c.add(new Chapter("Guide", List.of("The guide could not be loaded.")));
			out.add(new Tab("Guide", c));
		}
		tabs = out;
		return out;
	}

	private Tab tab() {
		return tabs.get(Math.min(tabIndex, tabs.size() - 1));
	}

	private Chapter chapter() {
		List<Chapter> c = tab().chapters();
		return c.get(Math.max(0, Math.min(chapterIndex, c.size() - 1)));
	}

	@Override
	protected void init() {
		pw = Math.min(width - 16, 460);
		ph = height - 16;
		px = (width - pw) / 2;
		py = 8;
		listW = Math.min(130, pw / 3);
		wrappedFor = -1;
	}

	/** Wraps the open chapter to the text column (only when the chapter or width changes). */
	private void wrap() {
		int key = tabIndex * 1000 + chapterIndex + width * 100000;
		if (key == wrappedFor) {
			return;
		}
		wrappedFor = key;
		wrapped.clear();
		wrappedColor.clear();
		int w = pw - listW - 26;
		for (String line : chapter().lines()) {
			String text = line;
			int color = Theme.TEXT;
			if (line.isBlank()) {
				wrapped.add(FormattedCharSequence.EMPTY);
				wrappedColor.add(color);
				continue;
			}
			if (line.startsWith("## ")) {
				text = line.substring(3);
				color = Theme.ACCENT;
			} else if (line.startsWith("- ")) {
				text = " • " + line.substring(2);
			}
			boolean first = true;
			int ww = line.startsWith("- ") ? w - font.width("    ") : w; // room for the bullet indent
			for (FormattedCharSequence part : font.split(Component.literal(text), ww)) {
				if (!first && line.startsWith("- ")) {
					// continue a bullet under its text, not under the dot
					wrapped.add(FormattedCharSequence.composite(Component.literal("    ").getVisualOrderText(), part));
				} else {
					wrapped.add(part);
				}
				wrappedColor.add(color);
				first = false;
			}
		}
		scroll = 0;
	}

	private int tabY() {
		return py + 6;
	}

	private int bodyY() {
		return py + 24;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		g.fill(0, 0, width, height, 0x90000000);
		g.fill(px, py, px + pw, py + ph, Theme.PANEL);
		g.outline(px, py, pw, ph, Theme.BORDER);
		super.extractRenderState(g, mx, my, pt);
		// Tabs
		int x = px + 8;
		for (int i = 0; i < tabs.size(); i++) {
			String t = tabs.get(i).title();
			int w = font.width(t) + 12;
			boolean on = i == tabIndex;
			boolean hov = mx >= x && mx < x + w && my >= tabY() - 2 && my < tabY() + 12;
			g.fill(x, tabY() - 2, x + w, tabY() + 12, on ? Theme.ACCENT : hov ? 0x40FFFFFF : 0x20FFFFFF);
			g.text(font, t, x + 6, tabY() + 1, on ? 0xFF000000 : Theme.TEXT, false);
			x += w + 4;
		}
		String close = "Esc to close";
		g.text(font, close, px + pw - 8 - font.width(close), tabY() + 1, Theme.TEXT_DISABLED, false);
		// Chapters
		int y = bodyY();
		List<Chapter> chs = tab().chapters();
		for (int i = 0; i < chs.size(); i++) {
			boolean on = i == chapterIndex;
			boolean hov = mx >= px + 4 && mx < px + listW && my >= y - 1 && my < y + 11;
			if (on || hov) {
				g.fill(px + 4, y - 1, px + listW, y + 11, on ? (Theme.ACCENT & 0xFFFFFF) | 0x50000000 : 0x20FFFFFF);
			}
			g.text(font, cut(chs.get(i).title(), listW - 12), px + 8, y + 1, on ? Theme.TEXT : Theme.TEXT_DIM, false);
			y += 12;
		}
		g.verticalLine(px + listW + 4, bodyY() - 2, py + ph - 6, Theme.SEPARATOR);
		// Text
		wrap();
		int tx = px + listW + 12;
		int top = bodyY();
		int bottom = py + ph - 6;
		g.text(font, chapter().title(), tx, top, Theme.ACCENT, true);
		top += 14;
		int max = maxScroll(bottom - top);
		scroll = Math.max(0, Math.min(scroll, max));
		g.enableScissor(tx - 2, top, px + pw - 4, bottom);
		int ly = top - Math.round(scroll);
		for (int i = 0; i < wrapped.size(); i++) {
			if (ly + 10 >= top && ly <= bottom) {
				g.text(font, wrapped.get(i), tx, ly, wrappedColor.get(i), false);
			}
			ly += 10;
		}
		g.disableScissor();
		if (max > 0) {
			int track = bottom - top;
			int bar = Math.max(10, track * track / (track + max));
			int by = top + Math.round((track - bar) * scroll / max);
			g.fill(px + pw - 4, by, px + pw - 2, by + bar, Theme.ACCENT);
		}
	}

	private int maxScroll(int view) {
		return Math.max(0, wrapped.size() * 10 - view + 4);
	}

	private String cut(String s, int w) {
		return font.width(s) <= w ? s : font.plainSubstrByWidth(s, w - font.width("...")) + "...";
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		double mx = e.x();
		double my = e.y();
		int x = px + 8;
		for (int i = 0; i < tabs.size(); i++) {
			int w = font.width(tabs.get(i).title()) + 12;
			if (mx >= x && mx < x + w && my >= tabY() - 2 && my < tabY() + 12) {
				if (i != tabIndex) {
					tabIndex = i;
					chapterIndex = 0;
				}
				return true;
			}
			x += w + 4;
		}
		if (mx >= px + 4 && mx < px + listW && my >= bodyY() - 1) {
			int i = (int) ((my - bodyY() + 1) / 12);
			if (i >= 0 && i < tab().chapters().size()) {
				chapterIndex = i;
				return true;
			}
		}
		return super.mouseClicked(e, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		scroll -= (float) (sy * 20);
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Tabs and chapter counts (smoke test), e.g. "Using Polychrome 12, SkyBlock guide 14". */
	public static String summaryForTest() {
		StringBuilder b = new StringBuilder();
		for (Tab t : load()) {
			if (b.length() > 0) {
				b.append(", ");
			}
			b.append(t.title()).append(' ').append(t.chapters().size());
		}
		return b.toString();
	}

	/** Lines of the open chapter after wrapping (smoke test). */
	public int wrappedLinesForTest() {
		wrap();
		return wrapped.size();
	}
}

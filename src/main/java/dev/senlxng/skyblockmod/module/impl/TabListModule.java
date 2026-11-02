package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.qol.TabLayout;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

/**
 * Custom tab list: while you hold Tab on SkyBlock, Hypixel's tab list is shown as clean cards
 * (one per widget: Area, Skills, Stats, ...) in Polychrome's style instead of the crowded
 * player grid. The player list shrinks to its "Players (n)" title unless you want names.
 * Off SkyBlock the normal tab list shows.
 */
public final class TabListModule extends Module {
	private static TabListModule instance;
	private static final int PAD = 4;
	private static final int LINE_H = 10;
	private static final int GAP = 6;

	private final BooleanSetting players = add(new BooleanSetting(
			"players", "Show player names", "List the players under \"Players (n)\" too", false));
	private final NumberSetting maxLines = add(new NumberSetting(
			"max", "Lines per card", "Cut long widgets after this many lines", 8, 3, 20, 1, ""));

	// Layout, rebuilt only when the tab list or the screen size changes
	private int builtVersion = -1;
	private int builtWidth = -1;
	private int builtHeight = -1;
	private boolean builtPlayers;
	private int builtMax;
	private List<TabLayout.Section> sections = List.of();
	private int[] cardX = new int[0];
	private int[] cardY = new int[0];
	private int[] cardW = new int[0];
	private int[] cardH = new int[0];
	private int panelW;
	private int panelH;
	/** True while ours draws (smoke test). */
	private boolean drawing;

	public TabListModule() {
		super("tab_list", "Tab List", "Hypixel's tab list as clean cards while you hold Tab", Category.HUD);
		if (instance == null) {
			instance = this;
			HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, vanilla -> (g, delta) -> {
				Minecraft mc = Minecraft.getInstance();
				TabListModule m = instance;
				if (m != null && m.isEnabled() && (SkyblockContext.onSkyblock() || m.testMode)
						&& (mc.options.keyPlayerList.isDown() || m.testMode) && SkyblockContext.tabCount() > 0) {
					m.draw(g, mc.font);
				} else {
					if (m != null) {
						m.drawing = false;
					}
					vanilla.extractRenderState(g, delta);
				}
			});
		}
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	private void layout(Font font, int screenW, int screenH) {
		int n = SkyblockContext.tabCount();
		String[] raw = new String[n];
		String[] clean = new String[n];
		boolean[] ind = new boolean[n];
		for (int i = 0; i < n; i++) {
			raw[i] = SkyblockContext.tabRaw(i);
			clean[i] = SkyblockContext.tabLine(i);
			ind[i] = SkyblockContext.tabIndented(i);
		}
		sections = TabLayout.sections(raw, clean, ind, n, players.get(), (int) Math.round(maxLines.get()));
		int k = sections.size();
		cardX = new int[k];
		cardY = new int[k];
		cardW = new int[k];
		cardH = new int[k];
		for (int i = 0; i < k; i++) {
			TabLayout.Section s = sections.get(i);
			int w = font.width(s.title());
			for (String l : s.lines()) {
				w = Math.max(w, font.width(l));
			}
			cardW[i] = Math.min(w, 200) + PAD * 2 + 2;
			cardH[i] = (1 + s.lines().size()) * LINE_H + PAD * 2 - 1;
		}
		// Columns: fill top to bottom, a new column when one gets taller than half the screen
		int maxColH = Math.max(80, screenH / 2);
		int x = 0;
		int y = 0;
		int colW = 0;
		panelH = 0;
		for (int i = 0; i < k; i++) {
			if (y > 0 && y + cardH[i] > maxColH) {
				x += colW + GAP;
				y = 0;
				colW = 0;
			}
			cardX[i] = x;
			cardY[i] = y;
			y += cardH[i] + GAP;
			colW = Math.max(colW, cardW[i]);
			panelH = Math.max(panelH, y - GAP);
		}
		panelW = x + colW;
		// Same width per column looks tidier
		for (int i = 0; i < k; i++) {
			int w = 0;
			for (int j = 0; j < k; j++) {
				if (cardX[j] == cardX[i]) {
					w = Math.max(w, cardW[j]);
				}
			}
			cardW[i] = w;
		}
		builtVersion = SkyblockContext.tabVersion();
		builtWidth = screenW;
		builtHeight = screenH;
		builtPlayers = players.get();
		builtMax = (int) Math.round(maxLines.get());
	}

	void draw(GuiGraphicsExtractor g, Font font) {
		drawing = true;
		int sw = g.guiWidth();
		int sh = g.guiHeight();
		if (builtVersion != SkyblockContext.tabVersion() || builtWidth != sw || builtHeight != sh || builtPlayers != players.get()
				|| builtMax != (int) Math.round(maxLines.get())) {
			layout(font, sw, sh);
		}
		float scale = panelW > sw - 20 ? (sw - 20) / (float) panelW : 1f;
		int ox = Math.round((sw - panelW * scale) / 2);
		int oy = 24; // below a boss bar
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(ox, oy);
		if (scale < 1f) {
			pose.scale(scale, scale);
		}
		for (int i = 0; i < sections.size(); i++) {
			TabLayout.Section s = sections.get(i);
			int x = cardX[i];
			int y = cardY[i];
			g.fill(x, y, x + cardW[i], y + cardH[i], 0xC0101014);
			g.fill(x, y, x + 2, y + cardH[i], Theme.ACCENT);
			int ty = y + PAD;
			g.text(font, s.title(), x + PAD + 2, ty, Theme.TEXT, true);
			for (String l : s.lines()) {
				ty += LINE_H;
				g.text(font, l, x + PAD + 4, ty, Theme.TEXT_DIM, true);
			}
		}
		pose.popMatrix();
	}

	private boolean testMode;

	/** Smoke test: draw ours without holding Tab. */
	public void setTestMode(boolean v) {
		testMode = v;
		builtVersion = -1;
	}

	public boolean drawingForTest() {
		return drawing;
	}

	public int sectionsForTest() {
		return sections.size();
	}
}

package dev.senlxng.skyblockmod.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.Polychrome;
import dev.senlxng.skyblockmod.PolychromeClient;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.UpcomingFeatures;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ButtonSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.module.setting.Setting;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Polychrome main menu (Right Shift).
 *
 * <p>Layout: header (title + search) / sidebar with categories and an "Edit HUD" button /
 * scrollable module cards / footer. Clicking a card's gear (or right-clicking the card) opens that module's settings.
 *
 * <p>Performance: everything the frame needs (filtered list, cut-down descriptions,
 * animation values) is prepared when something changes, so drawing allocates nothing.
 */
public final class MenuScreen extends Screen {
	// Layout constants, in GUI pixels (see docs/STYLE.md)
	private static final int MARGIN = 8;
	private static final int HEADER_H = 28;
	private static final int FOOTER_H = 16;
	private static final int SIDEBAR_W = 96;
	/** Categories in the sidebar and their row height (set in init). */
	private static final int SIDE_ROW = 14;
	private static final int SIDE_HEAD = 12;
	/** Title line above the cards ("Garden — Farming, pests ..." or "5 results"). */
	private static final int HEAD_H = 16;
	// Sidebar entries in order: a group heading (category null) or a category row
	private Category[] entryCat = new Category[0];
	private String[] entryLabel = new String[0];
	private int[] entryY = new int[0];
	private int sideContentH;
	private int sideListH;
	private float sideScroll;
	private final int[] moduleCount = new int[Category.VALUES.length];
	private final int[] enabledCount = new int[Category.VALUES.length];
	private dev.senlxng.skyblockmod.skyblock.Island island = dev.senlxng.skyblockmod.skyblock.Island.NONE;
	private static dev.senlxng.skyblockmod.skyblock.Island lastIsland;
	// Search
	private final MenuSearch.Doc[] docs;
	private final int[] hitScore;
	private final int[] hitSetting;
	private final String[] hitReason;
	private final String[] shortReason;
	private String headTitle = "";
	private String headSub = "";
	// Settings page: a setting found by search flashes for a moment
	private int highlightSetting = -1;
	private long highlightAt;
	private static final int CARD_H = 36;
	private static final int CARD_GAP = 4;
	private static final int SETTING_H = 30;
	private static final int TOGGLE_W = 20;
	private static final int TOGGLE_H = 10;
	private static final int GEAR = 14;
	private static final int EDITOR_W = 100;

	private static final int[] COLOR_PRESETS = {
			Theme.ACCENT, 0xFFFFFFFF, 0xFFFF5555, 0xFFFFAA00, 0xFFFFFF55,
			0xFF55FF55, 0xFF55FFFF, 0xFF5555FF, 0xFFFF55FF, 0xFFAAAAAA
	};

	/** Remembered between openings. */
	private static Category lastCategory = Category.GENERAL;

	private final List<Module> modules = ModuleManager.all();
	private Category category = lastCategory;
	private EditBox search;
	private String query = "";

	// Filtered card list (indexes into modules), rebuilt on search/category change
	private final int[] filtered;
	private int filteredCount;
	private final String[] shortDesc;
	private final String[] upcomingDesc;
	private int descWidth = -1;

	// Animation state, one float per module (allocated once per screen)
	private final float[] hoverAnim;
	private final float[] toggleAnim;
	private final float[] upcomingHover;
	private float openAnim;
	private float sidebarBarY = -1;
	private float scroll;
	private float scrollTarget;
	private long lastFrameNanos;

	// Settings view
	private Module settingsFor;
	/** When "Reset" was clicked once (a second click within 3 s resets), 0 = not armed. */
	private long resetArmedAt;
	private NumberSetting dragging;
	private int draggingX;
	private KeySetting listening;
	/** Keys pressed so far while recording a key (a combo is saved when the first key is let go). */
	private final int[] combo = new int[KeySetting.MAX];
	private int comboLen;
	// Setting descriptions cut to fit, rebuilt only when the module or width changes
	private Module settingDescFor;
	private int settingDescWidth = -1;
	private String[] settingDesc = new String[0];
	private final Map<Integer, String> keyNames = new HashMap<>();

	// Popup editors: a dropdown list for choices, a colour picker for colours
	private static final int PICKER_W = 128;
	private static final int PICKER_H = 118;
	private static final int SV_W = 116;
	private static final int SV_H = 60;
	private static final int HUE_H = 8;
	private static final int STRIPES = 58; // the picker is drawn as 58 two-pixel stripes
	private static final int DROP_ROW = 14;
	private Setting popupFor;
	private int popupX;
	private int popupY;
	private int popupW;
	private int popupH;
	private final float[] hsv = new float[3];
	private int dragPart; // 0 nothing, 1 colour square, 2 hue bar
	private EditBox hexBox;
	private boolean hexUpdating;

	// Layout, computed in init()
	private int px, py, pw, ph;
	private int sideX, sideY, sideH;
	private int cx, cy, cw, ch;

	private final String versionText = Polychrome.NAME + " " + Polychrome.VERSION;
	private String closeHint = "";

	public MenuScreen() {
		this(startCategory(), null);
	}

	/** The last tab, or the tab for the island you're on when you've moved since last time. */
	private static Category startCategory() {
		var here = dev.senlxng.skyblockmod.skyblock.SkyblockContext.island();
		if (here != lastIsland) {
			lastIsland = here;
			Category c = Category.forIsland(here);
			if (c != null) {
				lastCategory = c;
			}
		}
		return lastCategory;
	}

	/** Opens on a given tab, optionally straight into a module's settings. */
	public MenuScreen(Category startCategory, Module startSettings) {
		super(Component.literal(Polychrome.NAME));
		this.category = startCategory;
		this.settingsFor = startSettings;
		int n = modules.size();
		filtered = new int[n];
		shortDesc = new String[n];
		upcomingDesc = new String[UpcomingFeatures.LIST.size()];
		hoverAnim = new float[n];
		toggleAnim = new float[n];
		upcomingHover = new float[UpcomingFeatures.LIST.size()];
		docs = new MenuSearch.Doc[n];
		hitScore = new int[n];
		hitSetting = new int[n];
		hitReason = new String[n];
		shortReason = new String[n];
		for (int i = 0; i < n; i++) {
			Module m = modules.get(i);
			toggleAnim[i] = m.isEnabled() ? 1 : 0;
			List<Setting> st = m.settings();
			String[] names = new String[st.size()];
			String[] descs = new String[st.size()];
			for (int k = 0; k < st.size(); k++) {
				names[k] = st.get(k).name;
				descs[k] = st.get(k).description;
			}
			docs[i] = new MenuSearch.Doc(m.id, m.name, m.description, m.category.displayName, names, descs);
		}
	}

	// ------------------------------------------------------------------ setup

	@Override
	protected void init() {
		pw = Math.min(width - MARGIN * 4, 460);
		ph = Math.min(height - MARGIN * 4, 300);
		px = (width - pw) / 2;
		py = (height - ph) / 2;

		sideX = px;
		sideY = py + HEADER_H;
		sideH = ph - HEADER_H - FOOTER_H;
		cx = px + SIDEBAR_W + MARGIN;
		cy = py + HEADER_H + 4;
		cw = pw - SIDEBAR_W - MARGIN * 2;
		ch = ph - HEADER_H - FOOTER_H - 8;

		// Party Menu button (0.5.0) left of the search box, while the Party Menu module is on
		boolean partyButton = ModuleManager.byId("party") instanceof dev.senlxng.skyblockmod.module.impl.PartyModule pm
				&& pm.isEnabled();
		int partyW = partyButton ? 44 : 0;
		int searchW = Math.min(190, pw - font.width(Polychrome.NAME) - MARGIN * 4 - partyW);
		if (partyButton) {
			addRenderableWidget(Button.builder(Component.literal("Party"), b -> minecraft.gui.setScreen(
							new PartyScreen((dev.senlxng.skyblockmod.module.impl.PartyModule) ModuleManager.byId("party"))))
					.bounds(px + pw - searchW - MARGIN - partyW, py + 6, partyW - 4, 16).build());
		}
		search = new EditBox(font, px + pw - searchW - MARGIN, py + 6, searchW, 16, Component.literal("Search"));
		search.setHint(Component.literal("Search features & settings"));
		search.setMaxLength(48);
		search.setValue(query);
		search.setResponder(this::onSearchChanged);
		addRenderableWidget(search);

		buildSidebar();

		// Bottom of the sidebar: opens HUD edit mode, comes back here on Done/Esc
		addRenderableWidget(Button.builder(Component.literal("Edit HUD"), b -> minecraft.gui.setScreen(new HudEditScreen(this)))
				.bounds(sideX + 6, sideY + sideH - 26, SIDEBAR_W - 12, 20).build());

		String keyName = KeyMappingHelper.getBoundKeyOf(PolychromeClient.MENU_KEY).getDisplayName().getString();
		closeHint = keyName + " or Esc to close";

		descWidth = -1; // recut descriptions for the new width
		refilter();
	}

	private void onSearchChanged(String text) {
		closePopup();
		query = text.trim().toLowerCase(Locale.ROOT);
		settingsFor = null;
		scrollTarget = 0;
		refilter();
	}

	/**
	 * Sidebar: categories under their group headings ("Upcoming" only while something is
	 * planned). It scrolls when it doesn't fit above the Edit HUD button.
	 */
	private void buildSidebar() {
		island = dev.senlxng.skyblockmod.skyblock.SkyblockContext.island();
		java.util.Arrays.fill(moduleCount, 0);
		for (Module m : modules) {
			moduleCount[m.category.ordinal()]++;
		}
		List<Category> cats = new java.util.ArrayList<>();
		List<String> labels = new java.util.ArrayList<>();
		List<Integer> ys = new java.util.ArrayList<>();
		String group = null;
		int y = 0;
		for (Category c : Category.VALUES) {
			if (c == Category.UPCOMING && UpcomingFeatures.LIST.isEmpty()) {
				continue;
			}
			if (!c.group.equals(group)) {
				group = c.group;
				cats.add(null);
				labels.add(group.toUpperCase(Locale.ROOT));
				ys.add(y + (y == 0 ? 0 : 3));
				y += SIDE_HEAD + (y == 0 ? 0 : 3);
			}
			cats.add(c);
			labels.add(c.displayName);
			ys.add(y);
			y += SIDE_ROW;
		}
		entryCat = cats.toArray(new Category[0]);
		entryLabel = labels.toArray(new String[0]);
		entryY = new int[ys.size()];
		for (int i = 0; i < entryY.length; i++) {
			entryY[i] = ys.get(i);
		}
		sideContentH = y;
		sideListH = sideH - 4 - 30;
		sideScroll = Math.max(0, Math.min(sideScroll, Math.max(0, sideContentH - sideListH)));
		// Keep the selected tab in view
		for (int i = 0; i < entryCat.length; i++) {
			if (entryCat[i] == category && entryY[i] + SIDE_ROW > sideScroll + sideListH) {
				sideScroll = Math.min(Math.max(0, sideContentH - sideListH), entryY[i] + SIDE_ROW - sideListH);
			}
		}
	}

	/** Smoke test: why the top search result matched (null if its name/description explain it). */
	public String firstReasonForTest() {
		return filteredCount == 0 ? null : hitReason[filtered[0]];
	}

	/** Smoke test: types into the search box, returns the names of the modules shown. */
	public java.util.List<String> searchForTest(String q) {
		search.setValue(q);
		java.util.List<String> out = new java.util.ArrayList<>();
		for (int i = 0; i < filteredCount; i++) {
			out.add(modules.get(filtered[i]).name);
		}
		return out;
	}

	/** Rebuilds the visible card list. Only runs when search/category changes. */
	private void refilter() {
		int n = 0;
		String[] words = MenuSearch.words(query);
		boolean searching = words.length > 0;
		java.util.Arrays.fill(enabledCount, 0);
		for (int i = 0; i < modules.size(); i++) {
			Module m = modules.get(i);
			if (m.isEnabled()) {
				enabledCount[m.category.ordinal()]++;
			}
			hitReason[i] = null;
			hitSetting[i] = -1;
			if (searching) {
				MenuSearch.Hit h = MenuSearch.match(docs[i], words);
				if (h == null) {
					continue;
				}
				hitScore[i] = h.score();
				hitSetting[i] = h.setting();
				hitReason[i] = h.reason();
				filtered[n++] = i;
			} else if (m.category == category) {
				filtered[n++] = i;
			}
		}
		filteredCount = n;
		if (searching) {
			// Best match first; ties keep the menu's own order (insertion sort, tiny list)
			for (int i = 1; i < n; i++) {
				int v = filtered[i];
				int j = i - 1;
				while (j >= 0 && hitScore[filtered[j]] < hitScore[v]) {
					filtered[j + 1] = filtered[j];
					j--;
				}
				filtered[j + 1] = v;
			}
			headTitle = n == 0 ? "No results" : n + (n == 1 ? " result" : " results");
			headSub = n == 0 ? "Try fewer or other words" : "Enter opens the top one";
		} else {
			headTitle = category.displayName;
			headSub = category == Category.UPCOMING ? category.blurb
					: enabledCount[category.ordinal()] + " of " + moduleCount[category.ordinal()] + " on · " + category.blurb;
		}
		descWidth = -1;
		cutDescriptions();
	}

	/** Cuts descriptions to fit the card width once, instead of every frame. */
	private void cutDescriptions() {
		int w = cw - 12 - TOGGLE_W - GEAR - 16;
		if (w == descWidth) {
			return;
		}
		descWidth = w;
		for (int i = 0; i < modules.size(); i++) {
			shortDesc[i] = cut(modules.get(i).description, w);
			shortReason[i] = hitReason[i] == null ? null : cut(hitReason[i], w);
		}
		int uw = cw - 12 - font.width("Coming soon") - 12;
		for (int i = 0; i < upcomingDesc.length; i++) {
			upcomingDesc[i] = cut(UpcomingFeatures.LIST.get(i).description(), uw);
		}
	}

	private String cut(String s, int w) {
		if (font.width(s) <= w) {
			return s;
		}
		return font.plainSubstrByWidth(s, Math.max(0, w - font.width("..."))) + "...";
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(g, mouseX, mouseY, partialTick);
		float a = openAnim;
		g.fill(0, 0, width, height, Theme.fade(Theme.BACKDROP, a * 0.6f));
		g.fill(px, py, px + pw, py + ph, Theme.fade(Theme.PANEL, a));
		g.outline(px, py, pw, ph, Theme.fade(Theme.BORDER, a));
		// header and footer separators
		g.horizontalLine(px + 1, px + pw - 2, py + HEADER_H - 1, Theme.fade(Theme.SEPARATOR, a));
		g.horizontalLine(px + 1, px + pw - 2, py + ph - FOOTER_H, Theme.fade(Theme.SEPARATOR, a));
		g.verticalLine(px + SIDEBAR_W, py + HEADER_H - 1, py + ph - FOOTER_H, Theme.fade(Theme.SEPARATOR, a));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		long now = System.nanoTime();
		float dt = lastFrameNanos == 0 ? 0 : Math.min(0.1f, (now - lastFrameNanos) / 1_000_000_000f);
		lastFrameNanos = now;
		openAnim = Anim.approach(openAnim, 1, dt, 20);
		scroll = Anim.approach(scroll, scrollTarget, dt, 25);

		super.extractRenderState(g, mouseX, mouseY, partialTick); // background + search box

		float a = openAnim;
		g.text(font, Polychrome.NAME, px + MARGIN, py + 10, Theme.textFade(Theme.TEXT, a), true);
		g.fill(px + MARGIN, py + 20, px + MARGIN + font.width(Polychrome.NAME), py + 21, Theme.fade(Theme.ACCENT, a));

		drawSidebar(g, mouseX, mouseY, dt, a);

		if (settingsFor != null) {
			g.enableScissor(cx, cy, cx + cw, cy + ch);
			drawSettings(g, mouseX, mouseY, a);
			g.disableScissor();
		} else {
			// Title line: the tab's name and what's in it, or how many search results
			g.text(font, headTitle, cx + 2, cy + 2, Theme.textFade(Theme.TEXT, a), true);
			int tw = font.width(headTitle) + 8;
			g.text(font, cut(headSub, cw - tw - 2), cx + tw, cy + 2, Theme.textFade(Theme.TEXT_DISABLED, a), false);
			g.enableScissor(cx, listY(), cx + cw, cy + ch);
			if (category == Category.UPCOMING && query.isEmpty()) {
				drawUpcoming(g, mouseX, mouseY, dt, a);
			} else {
				drawCards(g, mouseX, mouseY, dt, a);
			}
			g.disableScissor();
		}
		if (popupFor != null) {
			drawPopup(g, mouseX, mouseY, partialTick);
		}

		int fy = py + ph - FOOTER_H + 4;
		g.text(font, closeHint, px + MARGIN, fy, Theme.textFade(Theme.TEXT_DISABLED, a), false);
		g.text(font, versionText, px + pw - MARGIN - font.width(versionText), fy, Theme.textFade(Theme.TEXT_DISABLED, a), false);
	}

	private void drawSidebar(GuiGraphicsExtractor g, int mouseX, int mouseY, float dt, float a) {
		boolean searching = !query.isEmpty();
		int top = sideY + 4;
		int base = top - Math.round(sideScroll);
		g.enableScissor(sideX + 1, top, sideX + SIDEBAR_W, top + sideListH);
		int selected = -1;
		for (int i = 0; i < entryCat.length; i++) {
			if (entryCat[i] == category) {
				selected = i;
			}
		}
		if (!searching && selected >= 0) {
			float targetY = base + entryY[selected];
			sidebarBarY = sidebarBarY < 0 ? targetY : Anim.approach(sidebarBarY, targetY, dt, 25);
			int by = Math.round(sidebarBarY);
			g.fill(sideX + 1, by, sideX + SIDEBAR_W, by + SIDE_ROW, Theme.fade(0x30FFFFFF, a));
			g.fill(sideX + 1, by, sideX + 3, by + SIDE_ROW, Theme.fade(Theme.ACCENT, a));
		}
		boolean inList = inside(mouseX, mouseY, sideX, top, SIDEBAR_W, sideListH);
		for (int i = 0; i < entryCat.length; i++) {
			int ry = base + entryY[i];
			Category c = entryCat[i];
			if (c == null) {
				g.text(font, entryLabel[i], sideX + 6, ry + 3, Theme.textFade(Theme.TEXT_DISABLED, a), false);
				continue;
			}
			boolean hovered = inList && inside(mouseX, mouseY, sideX, ry, SIDEBAR_W, SIDE_ROW);
			int color = !searching && c == category ? Theme.TEXT : hovered ? Theme.TEXT : Theme.TEXT_DIM;
			g.text(font, entryLabel[i], sideX + 10, ry + 3, Theme.textFade(color, a), true);
			if (c.usefulOn(island)) {
				// "useful here" dot after the name
				int dx = sideX + 10 + font.width(entryLabel[i]) + 3;
				g.fill(dx, ry + 6, dx + 3, ry + 9, Theme.fade(Theme.ACCENT, a));
			}
			int count = moduleCount[c.ordinal()];
			if (count > 0) {
				String n = String.valueOf(count);
				g.text(font, n, sideX + SIDEBAR_W - 6 - font.width(n), ry + 3, Theme.textFade(Theme.TEXT_DISABLED, a), false);
			}
		}
		g.disableScissor();
		if (sideScroll < sideContentH - sideListH - 1) {
			// More below: fade the bottom rows out so the cut-off line reads as "scroll down"
			g.fillGradient(sideX + 1, top + sideListH - 12, sideX + SIDEBAR_W - 3, top + sideListH, 0x00000000, Theme.fade(Theme.PANEL, a));
		}
		if (sideContentH > sideListH) {
			// A thin scroll bar: the list is longer than the space
			int barH = Math.max(10, sideListH * sideListH / sideContentH);
			int barY = top + Math.round((sideListH - barH) * (sideScroll / (sideContentH - sideListH)));
			g.fill(sideX + SIDEBAR_W - 2, barY, sideX + SIDEBAR_W - 1, barY + barH, Theme.fade(0x60FFFFFF, a));
		}
	}

	/** Smoke test: the module on the n-th visible card, or null. */
	public Module cardModule(int n) {
		return n < filteredCount ? modules.get(filtered[n]) : null;
	}

	/** Smoke test: GUI point in the middle of the n-th card's on/off switch. */
	public int[] toggleSpot(int n) {
		int y = listY() - Math.round(scroll) + n * (CARD_H + CARD_GAP);
		return new int[] {cx + cw - 6 - TOGGLE_W / 2, y + CARD_H / 2};
	}

	/** Top of the card list (below the title line). */
	private int listY() {
		return cy + HEAD_H;
	}

	private int listH() {
		return ch - HEAD_H;
	}

	private void drawCards(GuiGraphicsExtractor g, int mouseX, int mouseY, float dt, float a) {
		if (filteredCount == 0) {
			String msg = query.isEmpty() ? "Nothing here yet" : "Nothing matches \"" + query + "\"";
			g.centeredText(font, cut(msg, cw - 8), cx + cw / 2, listY() + listH() / 2 - 8, Theme.textFade(Theme.TEXT_DIM, a));
			if (!query.isEmpty()) {
				g.centeredText(font, "Search looks in names, settings and commands", cx + cw / 2, listY() + listH() / 2 + 4,
						Theme.textFade(Theme.TEXT_DISABLED, a));
			}
			return;
		}
		boolean searching = !query.isEmpty();
		boolean mouseInContent = inside(mouseX, mouseY, cx, listY(), cw, listH());
		int y = listY() - Math.round(scroll);
		for (int i = 0; i < filteredCount; i++, y += CARD_H + CARD_GAP) {
			int idx = filtered[i];
			Module m = modules.get(idx);
			boolean hovered = mouseInContent && inside(mouseX, mouseY, cx, y, cw, CARD_H);
			hoverAnim[idx] = Anim.approach(hoverAnim[idx], hovered ? 1 : 0, dt, 30);
			toggleAnim[idx] = Anim.approach(toggleAnim[idx], m.isEnabled() ? 1 : 0, dt, 25);
			if (y + CARD_H < listY() || y > cy + ch) {
				continue; // off screen: skip drawing
			}
			g.fill(cx, y, cx + cw, y + CARD_H, Theme.fade(Theme.lerp(Theme.CARD, Theme.CARD_HOVER, hoverAnim[idx]), a));
			g.outline(cx, y, cw, CARD_H, Theme.fade(Theme.BORDER, a));
			g.text(font, m.name, cx + 6, y + 7, Theme.textFade(Theme.TEXT, a), true);
			if (searching) {
				// Which tab it lives in, next to the name
				g.text(font, m.category.displayName, cx + 6 + font.width(m.name) + 6, y + 7, Theme.textFade(Theme.TEXT_DISABLED, a), false);
			}
			if (searching && shortReason[idx] != null) {
				g.text(font, shortReason[idx], cx + 6, y + 20, Theme.textFade(Theme.ACCENT, a), true);
			} else {
				g.text(font, shortDesc[idx], cx + 6, y + 20, Theme.textFade(Theme.TEXT_DIM, a), true);
			}

			int tx = cx + cw - 6 - TOGGLE_W;
			int ty = y + (CARD_H - TOGGLE_H) / 2;
			drawToggle(g, tx, ty, toggleAnim[idx], a);

			if (!m.settings().isEmpty()) {
				int gx = tx - 6 - GEAR;
				int gy = y + (CARD_H - GEAR) / 2;
				boolean gearHover = mouseInContent && inside(mouseX, mouseY, gx, gy, GEAR, GEAR);
				g.fill(gx, gy, gx + GEAR, gy + GEAR, Theme.fade(gearHover ? 0xFF3A3A3A : 0xFF202020, a));
				g.outline(gx, gy, GEAR, GEAR, Theme.fade(gearHover ? Theme.BORDER_FOCUS : Theme.BORDER, a));
				g.centeredText(font, "⚙", gx + GEAR / 2 + 1, gy + 3, Theme.textFade(gearHover ? Theme.TEXT : Theme.TEXT_DIM, a));
			}
		}
	}

	private void drawToggle(GuiGraphicsExtractor g, int x, int y, float t, float a) {
		g.fill(x, y, x + TOGGLE_W, y + TOGGLE_H, Theme.fade(Theme.lerp(Theme.TOGGLE_OFF_TRACK, Theme.ACCENT, t), a));
		g.outline(x, y, TOGGLE_W, TOGGLE_H, Theme.fade(Theme.BORDER, a));
		int knobX = x + 1 + Math.round(t * (TOGGLE_W - 2 - 8));
		g.fill(knobX, y + 1, knobX + 8, y + TOGGLE_H - 1,
				Theme.fade(Theme.lerp(Theme.TOGGLE_OFF_KNOB, Theme.TOGGLE_ON_KNOB, t), a));
	}

	private void drawUpcoming(GuiGraphicsExtractor g, int mouseX, int mouseY, float dt, float a) {
		if (UpcomingFeatures.LIST.isEmpty()) {
			g.centeredText(font, "Everything planned is built.", cx + cw / 2, cy + ch / 2 - 8, Theme.textFade(Theme.TEXT_DIM, a));
			g.centeredText(font, "New ideas will show up here.", cx + cw / 2, cy + ch / 2 + 4, Theme.textFade(Theme.TEXT_DISABLED, a));
			return;
		}
		boolean mouseInContent = inside(mouseX, mouseY, cx, listY(), cw, listH());
		int y = listY() - Math.round(scroll);
		List<UpcomingFeatures.Entry> list = UpcomingFeatures.LIST;
		int soonW = font.width("Coming soon");
		for (int i = 0; i < list.size(); i++, y += CARD_H + CARD_GAP) {
			boolean hovered = mouseInContent && inside(mouseX, mouseY, cx, y, cw, CARD_H);
			upcomingHover[i] = Anim.approach(upcomingHover[i], hovered ? 1 : 0, dt, 30);
			if (y + CARD_H < cy || y > cy + ch) {
				continue;
			}
			g.fill(cx, y, cx + cw, y + CARD_H, Theme.fade(Theme.lerp(0x70000000, 0x80101010, upcomingHover[i]), a));
			g.outline(cx, y, cw, CARD_H, Theme.fade(0xFF3A3A3A, a));
			g.text(font, list.get(i).name(), cx + 6, y + 7, Theme.textFade(Theme.TEXT_DISABLED, a), true);
			g.text(font, upcomingDesc[i], cx + 6, y + 20, Theme.textFade(Theme.TEXT_DISABLED, a), false);
			g.text(font, "Coming soon", cx + cw - 6 - soonW, y + 14, Theme.textFade(Theme.TEXT_DISABLED, a), false);
		}
	}

	private boolean resetArmed() {
		return resetArmedAt != 0 && System.currentTimeMillis() - resetArmedAt < 3000;
	}

	/** Smoke test: clicks the settings page's Reset (call twice to reset). */
	public void clickResetForTest() {
		int y = cy - Math.round(scroll);
		String reset = resetArmed() ? "Click again to reset" : "Reset";
		clickSettings(cx + cw - font.width(reset) - 3, y + 6, 0);
	}

	private void drawSettings(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		Module m = settingsFor;
		int y = cy - Math.round(scroll);
		boolean backHover = inside(mouseX, mouseY, cx, y, 60, 16);
		g.text(font, "< Back", cx + 2, y + 4, Theme.textFade(backHover ? Theme.TEXT : Theme.TEXT_DIM, a), true);
		g.text(font, m.name, cx + 60, y + 4, Theme.textFade(Theme.TEXT, a), true);
		// "Reset" on the right: the first click arms it, a second within 3 s resets
		String reset = resetArmed() ? "Click again to reset" : "Reset";
		int rw = font.width(reset);
		boolean resetHover = inside(mouseX, mouseY, cx + cw - rw - 6, y, rw + 4, 16);
		g.text(font, reset, cx + cw - rw - 4, y + 4, Theme.textFade(resetArmed() ? Theme.ACCENT
				: resetHover ? Theme.TEXT : Theme.TEXT_DIM, a), true);
		y += 20;

		List<Setting> settings = m.settings();
		int ex = cx + cw - 6 - EDITOR_W;
		cutSettingDescriptions(m);
		for (int i = 0; i < settings.size(); i++, y += SETTING_H + CARD_GAP) {
			if (y + SETTING_H < cy || y > cy + ch) {
				continue;
			}
			Setting s = settings.get(i);
			g.fill(cx, y, cx + cw, y + SETTING_H, Theme.fade(Theme.CARD, a));
			float flash = i == highlightSetting ? Math.max(0, 1 - (System.currentTimeMillis() - highlightAt) / 2500f) : 0;
			g.outline(cx, y, cw, SETTING_H, Theme.fade(flash > 0 ? Theme.lerp(Theme.BORDER, Theme.ACCENT, flash) : Theme.BORDER, a));
			g.text(font, s.name, cx + 6, y + 5, Theme.textFade(Theme.TEXT, a), true);
			g.text(font, settingDesc[i], cx + 6, y + 17, Theme.textFade(Theme.TEXT_DIM, a), false);

			int ey = y + (SETTING_H - 16) / 2;
			boolean hover = inside(mouseX, mouseY, ex, ey, EDITOR_W, 16);
			if (s instanceof BooleanSetting b) {
				drawToggle(g, cx + cw - 6 - TOGGLE_W, y + (SETTING_H - TOGGLE_H) / 2, b.get() ? 1 : 0, a);
			} else if (s instanceof NumberSetting n) {
				drawSlider(g, n, ex, ey, hover || dragging == n, a);
			} else if (s instanceof ChoiceSetting c) {
				drawBox(g, ex, ey, hover, c.selected(), a);
			} else if (s instanceof ColorSetting c) {
				drawBox(g, ex, ey, hover, c.hex(), a);
				g.fill(ex + 3, ey + 3, ex + 13, ey + 13, Theme.fade(c.get(), a));
			} else if (s instanceof KeySetting k) {
				String label = listening == k ? (comboLen == 0 ? "> Press keys <" : "> " + comboName(combo, comboLen) + " <")
						: comboName(k.keys(), k.keys().length);
				drawBox(g, ex, ey, hover || listening == k, label, a);
			} else if (s instanceof ButtonSetting bs) {
				g.fill(ex, ey, ex + EDITOR_W, ey + 16, Theme.fade(hover ? 0xFF3A2A36 : 0xFF000000, a));
				g.outline(ex, ey, EDITOR_W, 16, Theme.fade(hover ? Theme.BORDER_FOCUS : Theme.ACCENT, a));
				g.centeredText(font, bs.label, ex + EDITOR_W / 2, ey + 4, Theme.textFade(Theme.TEXT, a));
			}
		}
	}

	/** Cuts setting descriptions so they never run under the editor on the right. */
	private void cutSettingDescriptions(Module m) {
		if (settingDescFor == m && settingDescWidth == cw) {
			return;
		}
		settingDescFor = m;
		settingDescWidth = cw;
		List<Setting> settings = m.settings();
		settingDesc = new String[settings.size()];
		for (int i = 0; i < settings.size(); i++) {
			Setting s = settings.get(i);
			int editor = s instanceof BooleanSetting ? TOGGLE_W
					: s instanceof NumberSetting ? EDITOR_W + 36 // room for the value text
					: EDITOR_W;
			settingDesc[i] = cut(s.description, cw - 12 - editor - 8);
		}
	}

	private void drawBox(GuiGraphicsExtractor g, int x, int y, boolean hover, String text, float a) {
		g.fill(x, y, x + EDITOR_W, y + 16, Theme.fade(0xFF000000, a));
		g.outline(x, y, EDITOR_W, 16, Theme.fade(hover ? Theme.BORDER_FOCUS : Theme.BORDER, a));
		g.centeredText(font, text, x + EDITOR_W / 2, y + 4, Theme.textFade(Theme.TEXT, a));
	}

	private void drawSlider(GuiGraphicsExtractor g, NumberSetting n, int x, int y, boolean hover, float a) {
		String value = n.display();
		int textW = font.width(value);
		g.text(font, value, x - 6 - textW, y + 4, Theme.textFade(Theme.TEXT, a), true);
		int trackY = y + 7;
		g.fill(x, trackY, x + EDITOR_W, trackY + 2, Theme.fade(0xFF3A3A3A, a));
		int knobX = x + (int) Math.round(n.fraction() * (EDITOR_W - 4));
		g.fill(x, trackY, knobX + 2, trackY + 2, Theme.fade(Theme.ACCENT, a));
		g.fill(knobX, y + 3, knobX + 4, y + 13, Theme.fade(hover ? Theme.TEXT : 0xFFCCCCCC, a));
	}

	/** "Left Shift + G", or "None". */
	private String comboName(int[] keys, int n) {
		if (n == 0) {
			return "None";
		}
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < n; i++) {
			if (i > 0) {
				b.append(" + ");
			}
			b.append(keyName(keys[i]));
		}
		return b.toString();
	}

	private String keyName(int key) {
		if (key == KeySetting.NONE) {
			return "None";
		}
		return keyNames.computeIfAbsent(key,
				k -> InputConstants.Type.KEYBOARD.getOrCreate(k).getDisplayName().getString());
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (popupFor != null) {
			if (inside(event.x(), event.y(), popupX, popupY, popupW, popupH)) {
				clickPopup(event, doubleClick);
			} else {
				closePopup(); // a click outside only closes the popup
			}
			return true;
		}
		if (super.mouseClicked(event, doubleClick)) {
			return true; // the search box took it
		}
		double mx = event.x();
		double my = event.y();
		int button = event.button();

		// Sidebar
		if (inside(mx, my, sideX, sideY + 4, SIDEBAR_W, sideListH)) {
			int base = sideY + 4 - Math.round(sideScroll);
			for (int i = 0; i < entryCat.length; i++) {
				if (entryCat[i] != null && inside(mx, my, sideX, base + entryY[i], SIDEBAR_W, SIDE_ROW)) {
					selectCategory(entryCat[i]);
					return true;
				}
			}
			return true;
		}
		if (!inside(mx, my, cx, cy, cw, ch)) {
			return false;
		}
		if (settingsFor != null) {
			return clickSettings(mx, my, button);
		}
		if (my < listY()) {
			return true; // title line
		}
		if (category == Category.UPCOMING && query.isEmpty()) {
			return true; // greyed-out cards do nothing
		}
		int y = listY() - Math.round(scroll);
		for (int i = 0; i < filteredCount; i++, y += CARD_H + CARD_GAP) {
			if (!inside(mx, my, cx, y, cw, CARD_H)) {
				continue;
			}
			int idx = filtered[i];
			Module m = modules.get(idx);
			int tx = cx + cw - 6 - TOGGLE_W;
			int gx = tx - 6 - GEAR;
			int gy = y + (CARD_H - GEAR) / 2;
			boolean onGear = !m.settings().isEmpty() && inside(mx, my, gx, gy, GEAR, GEAR);
			boolean onToggle = inside(mx, my, tx - 2, y, TOGGLE_W + 8, CARD_H);
			boolean settingHit = !query.isEmpty() && hitSetting[idx] >= 0;
			if (onGear || (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT && !m.settings().isEmpty()) || (settingHit && !onToggle && button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)) {
				openSettings(m, settingHit ? hitSetting[idx] : -1);
			} else if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
				m.toggle();
				refilter(); // updates the "x of y on" line
			}
			return true;
		}
		return false;
	}

	private boolean clickSettings(double mx, double my, int button) {
		int y = cy - Math.round(scroll);
		if (inside(mx, my, cx, y, 60, 16)) {
			closeSettings();
			return true;
		}
		String reset = resetArmed() ? "Click again to reset" : "Reset";
		int rw = font.width(reset);
		if (inside(mx, my, cx + cw - rw - 6, y, rw + 4, 16)) {
			if (resetArmed()) {
				for (Setting st : settingsFor.settings()) {
					st.reset(); // each change is saved like any other
				}
				resetArmedAt = 0;
			} else {
				resetArmedAt = System.currentTimeMillis();
			}
			return true;
		}
		y += 20;
		List<Setting> settings = settingsFor.settings();
		int ex = cx + cw - 6 - EDITOR_W;
		for (int i = 0; i < settings.size(); i++, y += SETTING_H + CARD_GAP) {
			if (!inside(mx, my, cx, y, cw, SETTING_H)) {
				continue;
			}
			Setting s = settings.get(i);
			int ey = y + (SETTING_H - 16) / 2;
			boolean onEditor = inside(mx, my, ex, ey, EDITOR_W, 16);
			if (s instanceof BooleanSetting b) {
				b.toggle();
			} else if (s instanceof NumberSetting n && onEditor) {
				dragging = n;
				draggingX = ex;
				n.setFraction((mx - ex - 2) / (EDITOR_W - 4));
			} else if (s instanceof ChoiceSetting c && onEditor) {
				if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) {
					c.previous(); // right-click steps back without opening the list
				} else {
					openPopup(c, ex, ey);
				}
			} else if (s instanceof ColorSetting c && onEditor) {
				openPopup(c, ex, ey);
			} else if (s instanceof KeySetting k && onEditor) {
				listening = k;
				comboLen = 0;
			} else if (s instanceof ButtonSetting bs && onEditor) {
				bs.press();
			}
			return true;
		}
		return false;
	}

	// ------------------------------------------------------------------ popups

	/** Opens the popup editor for setting number {@code index} of the open settings page (smoke test). */
	public void openPopupForTest(int index) {
		if (settingsFor == null || index < 0 || index >= settingsFor.settings().size()) {
			return;
		}
		// Scroll so the setting is visible, like it would be when you click it
		int top = 20 + index * (SETTING_H + CARD_GAP);
		float wanted = Math.max(0, Math.min(maxScroll(), top + SETTING_H - ch));
		scroll = scrollTarget = wanted;
		int y = cy - Math.round(scroll) + top;
		openPopup(settingsFor.settings().get(index), cx + cw - 6 - EDITOR_W, y + (SETTING_H - 16) / 2);
	}

	private void openPopup(Setting s, int ex, int ey) {
		closePopup();
		popupFor = s;
		if (s instanceof ChoiceSetting c) {
			popupW = EDITOR_W;
			popupH = c.size() * DROP_ROW + 4;
		} else if (s instanceof ColorSetting c) {
			popupW = PICKER_W;
			popupH = PICKER_H;
			Hsv.fromRgb(c.get(), hsv);
		}
		popupX = Math.max(px + 2, ex + EDITOR_W - popupW);
		popupY = ey + 18;
		if (popupY + popupH > py + ph - 2) {
			popupY = ey - popupH - 2; // not enough room below: open upwards
		}
		popupY = Math.max(py + 2, Math.min(popupY, py + ph - popupH - 2)); // always inside the panel
		if (s instanceof ColorSetting c) {
			hexBox = new EditBox(font, popupX + 6, popupY + 96, 72, 16, Component.literal("Hex colour"));
			hexBox.setMaxLength(9);
			hexBox.setValue(hexOf(c.get()));
			hexBox.setResponder(this::onHexTyped);
			addWidget(hexBox);
		}
	}

	private void closePopup() {
		if (hexBox != null) {
			removeWidget(hexBox);
			hexBox = null;
		}
		popupFor = null;
		dragPart = 0;
	}

	private static String hexOf(int argb) {
		return String.format("#%06X", argb & 0xFFFFFF);
	}

	private void onHexTyped(String text) {
		if (hexUpdating || !(popupFor instanceof ColorSetting c)) {
			return;
		}
		int parsed = ColorSetting.parse(text.trim(), Integer.MIN_VALUE);
		if (parsed != Integer.MIN_VALUE && text.trim().replace("#", "").length() == 6) {
			setColor(c, parsed, false);
			Hsv.fromRgb(parsed, hsv);
		}
	}

	/** Sets the colour, keeping the setting's own transparency. */
	private void setColor(ColorSetting c, int rgb, boolean updateHex) {
		int alpha = c.get() & 0xFF000000;
		if (alpha == 0) {
			alpha = 0xFF000000;
		}
		c.set(alpha | (rgb & 0xFFFFFF));
		if (updateHex && hexBox != null) {
			hexUpdating = true;
			hexBox.setValue(hexOf(rgb));
			hexUpdating = false;
		}
	}

	private void clickPopup(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		if (popupFor instanceof ChoiceSetting c) {
			int row = (int) ((my - popupY - 2) / DROP_ROW);
			if (row >= 0 && row < c.size()) {
				c.setIndex(row);
				closePopup();
			}
			return;
		}
		if (!(popupFor instanceof ColorSetting c)) {
			return;
		}
		if (hexBox != null && hexBox.isMouseOver(mx, my)) {
			setFocused(hexBox);
			hexBox.setFocused(true);
			hexBox.mouseClicked(event, doubleClick);
			return;
		}
		if (hexBox != null) {
			hexBox.setFocused(false);
		}
		int sx = popupX + 6;
		int sy = popupY + 6;
		if (inside(mx, my, sx, sy, SV_W, SV_H)) {
			dragPart = 1;
			dragPicker(mx, my);
		} else if (inside(mx, my, sx, sy + SV_H + 4, SV_W, HUE_H)) {
			dragPart = 2;
			dragPicker(mx, my);
		} else {
			for (int i = 0; i < COLOR_PRESETS.length; i++) {
				if (inside(mx, my, sx + i * 11, popupY + 82, 10, 10)) {
					setColor(c, COLOR_PRESETS[i], true);
					Hsv.fromRgb(COLOR_PRESETS[i], hsv);
					return;
				}
			}
		}
	}

	private void dragPicker(double mx, double my) {
		if (!(popupFor instanceof ColorSetting c)) {
			return;
		}
		int sx = popupX + 6;
		int sy = popupY + 6;
		if (dragPart == 1) {
			hsv[1] = clamp01((float) (mx - sx) / SV_W);
			hsv[2] = 1 - clamp01((float) (my - sy) / SV_H);
		} else if (dragPart == 2) {
			hsv[0] = clamp01((float) (mx - sx) / SV_W);
		}
		setColor(c, Hsv.toRgb(hsv[0], hsv[1], hsv[2]), true);
	}

	private static float clamp01(float f) {
		return f < 0 ? 0 : (f > 1 ? 1 : f);
	}

	private void drawPopup(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		g.fill(popupX, popupY, popupX + popupW, popupY + popupH, 0xF0101010);
		g.outline(popupX, popupY, popupW, popupH, Theme.BORDER_FOCUS);
		if (popupFor instanceof ChoiceSetting c) {
			for (int i = 0; i < c.size(); i++) {
				int ry = popupY + 2 + i * DROP_ROW;
				if (inside(mouseX, mouseY, popupX, ry, popupW, DROP_ROW)) {
					g.fill(popupX + 1, ry, popupX + popupW - 1, ry + DROP_ROW, 0x40FFFFFF);
				}
				if (i == c.index()) {
					g.fill(popupX + 1, ry, popupX + 3, ry + DROP_ROW, Theme.ACCENT);
				}
				g.text(font, c.option(i), popupX + 7, ry + 3, i == c.index() ? Theme.TEXT : Theme.TEXT_DIM, false);
			}
			return;
		}
		if (!(popupFor instanceof ColorSetting c)) {
			return;
		}
		int sx = popupX + 6;
		int sy = popupY + 6;
		int stripe = SV_W / STRIPES;
		// Saturation left to right, brightness top to bottom (each stripe is a vertical gradient)
		for (int i = 0; i < STRIPES; i++) {
			int top = Hsv.toRgb(hsv[0], i / (float) (STRIPES - 1), 1f);
			g.fillGradient(sx + i * stripe, sy, sx + (i + 1) * stripe, sy + SV_H, top, 0xFF000000);
		}
		int cx2 = sx + Math.round(hsv[1] * (SV_W - 1));
		int cy2 = sy + Math.round((1 - hsv[2]) * (SV_H - 1));
		g.outline(cx2 - 2, cy2 - 2, 5, 5, 0xFFFFFFFF);
		// Hue bar
		int hy = sy + SV_H + 4;
		for (int i = 0; i < STRIPES; i++) {
			g.fill(sx + i * stripe, hy, sx + (i + 1) * stripe, hy + HUE_H, Hsv.toRgb(i / (float) STRIPES, 1f, 1f));
		}
		int hx = sx + Math.round(hsv[0] * (SV_W - 1));
		g.fill(hx - 1, hy - 1, hx + 2, hy + HUE_H + 1, 0xFFFFFFFF);
		// Preset swatches
		for (int i = 0; i < COLOR_PRESETS.length; i++) {
			int x = sx + i * 11;
			g.fill(x, popupY + 82, x + 10, popupY + 92, COLOR_PRESETS[i]);
			if ((COLOR_PRESETS[i] & 0xFFFFFF) == (c.get() & 0xFFFFFF)) {
				g.outline(x - 1, popupY + 81, 12, 12, Theme.BORDER_FOCUS);
			}
		}
		// Hex box and preview
		if (hexBox != null) {
			hexBox.extractRenderState(g, mouseX, mouseY, partialTick);
		}
		g.fill(popupX + 84, popupY + 96, popupX + popupW - 6, popupY + 112, c.get() | 0xFF000000);
		g.outline(popupX + 84, popupY + 96, popupW - 90, 16, Theme.BORDER);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragPart != 0) {
			dragPicker(event.x(), event.y());
			return true;
		}
		if (dragging != null) {
			dragging.setFraction((event.x() - draggingX - 2) / (EDITOR_W - 4));
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = null;
		dragPart = 0;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (popupFor != null) {
			closePopup(); // the popup is placed for the current scroll position
		}
		if (inside(mouseX, mouseY, cx, cy, cw, ch)) {
			scrollTarget = (float) Math.max(0, Math.min(maxScroll(), scrollTarget - scrollY * 24));
			return true;
		}
		if (inside(mouseX, mouseY, sideX, sideY, SIDEBAR_W, sideH)) {
			sideScroll = (float) Math.max(0, Math.min(Math.max(0, sideContentH - sideListH), sideScroll - scrollY * 14));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private float maxScroll() {
		int contentH;
		if (settingsFor != null) {
			contentH = 20 + settingsFor.settings().size() * (SETTING_H + CARD_GAP);
		} else if (category == Category.UPCOMING && query.isEmpty()) {
			contentH = UpcomingFeatures.LIST.size() * (CARD_H + CARD_GAP);
		} else {
			contentH = filteredCount * (CARD_H + CARD_GAP);
		}
		return Math.max(0, contentH - CARD_GAP - (settingsFor != null ? ch : listH()));
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		if (listening != null && comboLen > 0) {
			listening.set(java.util.Arrays.copyOf(combo, comboLen));
			listening = null;
			comboLen = 0;
			return true;
		}
		return super.keyReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (popupFor != null) {
			if (event.isEscape() || (hexBox != null && hexBox.isFocused() && event.key() == InputConstants.KEY_RETURN)) {
				closePopup();
				return true;
			}
			if (hexBox != null && hexBox.isFocused()) {
				return hexBox.keyPressed(event) || true; // typing a colour must not trigger menu keys
			}
		}
		if (listening != null) {
			if (event.isEscape()) {
				listening.set(KeySetting.NONE);
				listening = null;
				return true;
			}
			// Collect keys held together; the combo is saved when the first one is let go
			boolean seen = false;
			for (int i = 0; i < comboLen; i++) {
				seen |= combo[i] == event.key();
			}
			if (!seen && comboLen < combo.length) {
				combo[comboLen++] = event.key();
			}
			return true;
		}
		if (event.isEscape() && settingsFor != null) {
			closeSettings();
			return true;
		}
		if (event.isEscape() && !query.isEmpty()) {
			search.setValue(""); // first Esc clears the search, the next closes the menu
			return true;
		}
		boolean enter = event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER;
		if (enter && search.isFocused() && !query.isEmpty() && filteredCount > 0) {
			openTopResult();
			return true;
		}
		if (event.key() == InputConstants.KEY_F && event.hasControlDownWithQuirk()) {
			setFocused(search);
			return true;
		}
		if (event.key() == KeyMappingHelper.getBoundKeyOf(PolychromeClient.MENU_KEY).getValue()) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (listening != null) {
			return true; // don't type into the search box while binding a key
		}
		if (popupFor == null && !search.isFocused() && event.isAllowedChatCharacter() && event.codepoint() != ' ') {
			setFocused(search); // just start typing to search
		}
		return super.charTyped(event);
	}

	// ------------------------------------------------------------------ helpers

	private void selectCategory(Category c) {
		closePopup();
		category = c;
		lastCategory = c;
		settingsFor = null;
		scroll = scrollTarget = 0;
		if (!query.isEmpty()) {
			search.setValue(""); // calls onSearchChanged -> refilter
		} else {
			refilter();
		}
	}

	private void openSettings(Module m) {
		openSettings(m, -1);
	}

	/** Opens a module's settings; {@code setting} >= 0 scrolls to that setting and makes it flash. */
	private void openSettings(Module m, int setting) {
		settingsFor = m;
		scroll = scrollTarget = 0;
		highlightSetting = setting;
		highlightAt = System.currentTimeMillis();
		if (setting >= 0) {
			int top = 20 + setting * (SETTING_H + CARD_GAP);
			scroll = scrollTarget = Math.max(0, Math.min(maxScroll(), top + SETTING_H - ch + 8));
		}
	}

	/** Enter in the search box: the top result's settings (or turns it on/off if it has none). */
	private void openTopResult() {
		int idx = filtered[0];
		Module m = modules.get(idx);
		if (!m.settings().isEmpty()) {
			openSettings(m, hitSetting[idx]);
		} else {
			m.toggle();
			refilter();
		}
	}

	private void closeSettings() {
		closePopup();
		settingsFor = null;
		listening = null;
		scroll = scrollTarget = 0;
	}

	private static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && my >= y && mx < x + w && my < y + h;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void removed() {
		ConfigManager.markDirty();
		super.removed();
	}
}

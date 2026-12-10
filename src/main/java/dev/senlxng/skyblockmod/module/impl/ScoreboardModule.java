package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.scoreboard.RainbowPurse;
import dev.senlxng.skyblockmod.scoreboard.SidebarFormatter;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * M12: the sidebar redrawn in Polychrome's style, movable and scalable in Edit HUD, with
 * optional extra lines and a quest section (objective + slayer quest) at the bottom. The
 * vanilla sidebar is hidden only while this one is showing.
 */
public final class ScoreboardModule extends Module implements TickListener {
	private static final int MAX_LINES = 24;
	private static ScoreboardModule instance;

	private final BooleanSetting skyblockOnly = add(new BooleanSetting(
			"skyblock_only", "Only on SkyBlock", "Elsewhere (lobbies, other games) keep the normal scoreboard", true));
	private final BooleanSetting questSection = add(new BooleanSetting(
			"quest_section", "Quest section", "Your objective and slayer quest at the bottom", true));
	private final BooleanSetting showLevel = add(new BooleanSetting(
			"show_level", "SkyBlock level", "Add your SkyBlock level (from the tab list)", true));
	private final BooleanSetting showProfile = add(new BooleanSetting(
			"show_profile", "Profile", "Add your profile name (from the tab list)", true));
	private final BooleanSetting hideWebsite = add(new BooleanSetting(
			"hide_website", "Hide hypixel.net line", "Drop the website line at the bottom", true));
	private final BooleanSetting hideInMenus = add(new BooleanSetting(
			"hide_in_menus", "Hide in menus", "Hide the scoreboard while a chest, the Bazaar, the AH or your inventory is open", true));
	private boolean hiddenByMenu;
	private final NumberSetting opacity = add(new NumberSetting(
			"opacity", "Background", "Background opacity", 63, 0, 100, 1, "%"));
	private final ColorSetting accent = add(new ColorSetting(
			"accent", "Accent colour", "Colour of the bar on the left", Theme.ACCENT));
	private final BooleanSetting rainbowPurse = add(new BooleanSetting(
			"rainbow_purse", "Rainbow Purse", "Each digit of a big purse gets its own rainbow colour", true));
	private final NumberSetting rainbowFrom = add(new NumberSetting(
			"rainbow_from", "Rainbow from", "Purse needed for the rainbow, in millions of coins", 10, 0, 1000, 1, "M"));
	private final ChoiceSetting rainbowColors = add(new ChoiceSetting(
			"rainbow_colors", "Purse colours", "How the purse digits are coloured", 0, labels(RainbowPurse.Colors.values())));
	private final ChoiceSetting rainbowBounce = add(new ChoiceSetting(
			"rainbow_bounce", "Purse bounce", "How the purse digits bounce", 1, labels(RainbowPurse.Bounce.values())));
	private final NumberSetting rainbowSpeed = add(new NumberSetting(
			"rainbow_speed", "Purse speed", "How fast the colours and bounce move", 1, 0.25, 3, 0.25, "x"));

	/** The purse line drawn digit by digit (set on a tick, read every frame). */
	private volatile int purseLine = -1;
	private volatile RainbowPurse.Split purse;
	private static final String[] CHARS = new String[128];

	private static String[] labels(Enum<?>[] values) {
		String[] out = new String[values.length];
		for (int i = 0; i < values.length; i++) {
			out[i] = values[i] instanceof RainbowPurse.Bounce b ? b.label : ((RainbowPurse.Colors) values[i]).label;
		}
		return out;
	}

	private final TextBoxElement hud = addHud(new TextBoxElement("scoreboard", "Scoreboard", 1f, 0.5f,
			"§e§lSKYBLOCK", "§7 Late Summer 24th", " §7⏣ §bVillage", "", "Purse: §61,234,567",
			"Bits: §b1,234", "", "§7Level: §b234", "", "§e§lQuest", "§f» Talk to the Banker") {
		@Override
		protected boolean drawLine(GuiGraphicsExtractor g, Font font, int line, int x, int y) {
			return drawPurse(g, font, line, x, y);
		}
	});

	private final String[] buf = new String[MAX_LINES];
	private int builtVersion = -1;
	private int builtStamp = -1;
	private int tickCounter;
	private boolean showing;

	public ScoreboardModule() {
		super("scoreboard", "Scoreboard",
				"The sidebar in Polychrome's style: movable, with extra info and your current quest", Category.HUD);
		if (instance == null) {
			instance = this;
			// The vanilla sidebar draws only while ours isn't showing
			HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, vanilla -> (g, delta) -> {
				if (instance == null || (!instance.showing && !instance.hiddenByMenu)) {
					vanilla.extractRenderState(g, delta);
				}
			});
		}
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		builtVersion = -1;
		tickCounter = 10;
	}

	@Override
	protected void onDisable() {
		showing = false;
		hud.clear();
	}

	private int stamp() {
		int s = questSection.get() ? 1 : 0;
		s |= showLevel.get() ? 2 : 0;
		s |= showProfile.get() ? 4 : 0;
		s |= hideWebsite.get() ? 8 : 0;
		s |= rainbowPurse.get() ? 16 : 0;
		s ^= rainbowFrom.getInt() << 5;
		return s;
	}

	@Override
	public void onTick(Minecraft mc) {
		boolean menu = hideInMenus.get() && mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>;
		if (menu != hiddenByMenu) {
			hiddenByMenu = menu;
			if (menu) {
				showing = false;
				hud.clear();
			}
			builtVersion = -1;
			tickCounter = 10;
		}
		if (menu) {
			return;
		}
		if (++tickCounter < 10) {
			return;
		}
		tickCounter = 0;
		hud.backgroundAlpha = (int) Math.round(opacity.get() * 2.55);
		hud.accent = accent.get();
		boolean want = SkyblockContext.sidebarCount() > 0 && (!skyblockOnly.get() || SkyblockContext.onSkyblock());
		if (!want) {
			showing = false;
			hud.clear();
			builtVersion = -1;
			return;
		}
		// The quest lines come from the same scoreboard read, so the version covers them too
		int version = SkyblockContext.sidebarVersion();
		int stamp = stamp();
		if (version != builtVersion || stamp != builtStamp) {
			builtVersion = version;
			builtStamp = stamp;
			List<String> lines = build();
			int n = Math.min(lines.size(), MAX_LINES);
			for (int i = 0; i < n; i++) {
				buf[i] = lines.get(i);
			}
			hud.setLines(buf, n, mc.font);
			findPurse(n);
		}
		showing = true;
	}

	private List<String> build() {
		List<String> sidebar = new ArrayList<>(SkyblockContext.sidebarCount());
		for (int i = 0; i < SkyblockContext.sidebarCount(); i++) {
			sidebar.add(SkyblockContext.sidebarLine(i));
		}
		List<String> extras = new ArrayList<>(2);
		if (showLevel.get() && SkyblockContext.sbLevel() > 0) {
			extras.add("§7Level: §b" + SkyblockContext.sbLevel());
		}
		if (showProfile.get() && !SkyblockContext.profile().isEmpty()) {
			extras.add("§7Profile: §a" + SkyblockContext.profile());
		}
		List<String> quest = new ArrayList<>(4);
		if (questSection.get()) {
			StringBuilder objective = new StringBuilder();
			for (int i = 0; i < SkyblockContext.objectiveCount(); i++) {
				if (i > 0) {
					objective.append(' ');
				}
				objective.append(SkyblockContext.objectiveLine(i));
			}
			if (!objective.isEmpty()) {
				quest.add("§f» " + objective);
			}
			String boss = SkyblockContext.slayerBoss();
			if (boss != null && !boss.isEmpty()) {
				String progress = SkyblockContext.slayerProgress();
				quest.add("§cSlayer: §f" + boss + (progress == null || progress.isEmpty() ? "" : " §7" + progress));
			}
			if (!quest.isEmpty()) {
				quest.add(0, "§e§lQuest");
			}
		}
		return SidebarFormatter.build(SkyblockContext.sidebarTitle(), sidebar,
				// Hypixel's own quest blocks are only replaced when we have something to show instead
				new SidebarFormatter.Options(hideWebsite.get(), questSection.get() && !quest.isEmpty()), extras, quest);
	}

	private void findPurse(int n) {
		purseLine = -1;
		purse = null;
		if (!rainbowPurse.get()) {
			return;
		}
		double from = rainbowFrom.get() * 1_000_000;
		for (int i = 0; i < n; i++) {
			RainbowPurse.Split sp = RainbowPurse.split(buf[i], from);
			if (sp != null) {
				purse = sp;
				purseLine = i;
				return;
			}
		}
	}

	private boolean drawPurse(GuiGraphicsExtractor g, Font font, int line, int x, int y) {
		RainbowPurse.Split sp = purse;
		if (line != purseLine || sp == null) {
			return false;
		}
		g.text(font, sp.prefix(), x, y, Theme.TEXT_DIM, true);
		float cx = x + font.width(sp.prefix());
		double t = (System.nanoTime() / 1e9) * rainbowSpeed.get();
		RainbowPurse.Colors cm = RainbowPurse.Colors.values()[rainbowColors.index()];
		RainbowPurse.Bounce bm = RainbowPurse.Bounce.values()[rainbowBounce.index()];
		String num = sp.number();
		int n = num.length();
		for (int i = 0; i < n; i++) {
			String c = ch(num.charAt(i));
			float lift = RainbowPurse.lift(bm, i, n, t);
			int color = Character.isDigit(num.charAt(i)) ? 0xFF000000 | RainbowPurse.color(cm, i, n, t) : Theme.TEXT_DIM;
			g.pose().pushMatrix();
			g.pose().translate(cx, y - lift);
			g.text(font, c, 0, 0, color, true);
			g.pose().popMatrix();
			cx += font.width(c);
		}
		if (!sp.suffix().isEmpty()) {
			g.text(font, sp.suffix(), (int) cx, y, Theme.TEXT_DIM, true);
		}
		return true;
	}

	private static String ch(char c) {
		if (c < 128) {
			String s = CHARS[c];
			if (s == null) {
				s = String.valueOf(c);
				CHARS[c] = s;
			}
			return s;
		}
		return String.valueOf(c);
	}

	/** True while the vanilla sidebar is hidden and ours shows (smoke test). */
	public boolean showing() {
		return showing;
	}

	/** Lines on screen right now, without colour codes (smoke test). */
	public List<String> plainLines() {
		List<String> out = new ArrayList<>();
		for (String s : build()) {
			out.add(TextUtil.clean(s));
		}
		return out;
	}
}

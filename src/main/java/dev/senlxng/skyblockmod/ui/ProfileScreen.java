package dev.senlxng.skyblockmod.ui;

import dev.senlxng.skyblockmod.dungeon.Gear;
import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import dev.senlxng.skyblockmod.itemlist.ItemStacks;
import dev.senlxng.skyblockmod.module.impl.ProfileViewerModule;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.profile.ProfileCompare;
import dev.senlxng.skyblockmod.profile.ProfileData;
import dev.senlxng.skyblockmod.skyblock.Skill;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Profile Viewer screen (0.5.23-alpha): tabs Gear, Accessories &amp; Pets, Stats, Money for one
 * player. Data comes from {@link ProfileViewerModule#lookup}; the screen waits while it loads.
 */
public final class ProfileScreen extends Screen {
	private static final int PAD = 8;
	private static final int HEADER = 62;
	private static final int SLOT = 18;
	private static final String[] TABS = {"Gear", "Accessories & Pets", "Stats", "Money", "Compare", "Collections", "Minions", "Bestiary", "Garden"};

	private final ProfileViewerModule module;
	private ProfileViewerModule.Entry entry;
	private int tab;
	private int scroll;
	private int px;
	private int py;
	private int pw;
	private int ph;
	private boolean hadData;
	/** Hovered item this frame -> tooltip. */
	private Gear.Item hover;

	public ProfileScreen(ProfileViewerModule module, ProfileViewerModule.Entry entry) {
		this(module, entry, 0);
	}

	public ProfileScreen(ProfileViewerModule module, ProfileViewerModule.Entry entry, int tab) {
		super(Component.literal("Profile Viewer"));
		this.module = module;
		this.entry = entry;
		this.tab = tab;
	}

	public static final int COMPARE_TAB = 4;

	@Override
	protected void init() {
		pw = Math.min(width - 16, 360);
		ph = Math.min(height - 16, 250);
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		hadData = entry.data != null;
		int x = px + PAD;
		for (int i = 0; i < TABS.length; i++) {
			int idx = i;
			int w = font.width(TABS[i]) + 10;
			int rowY = i < 5 ? py + 24 : py + 42;
			if (i == 5) {
				x = px + PAD;
			}
			Button b = Button.builder(Component.literal(TABS[i]), btn -> {
				tab = idx;
				scroll = 0;
				rebuildWidgets();
			}).bounds(x, rowY, w, 16).build();
			b.active = i != tab;
			addRenderableWidget(b);
			x += w + 3;
		}
		addRenderableWidget(Button.builder(Component.literal("↻"), b -> {
			entry = module.lookup(entry.name, true);
			rebuildWidgets();
		}).bounds(px + pw - PAD - 16, py + 4, 16, 16).build());
		ProfileData d = entry.data;
		if (d != null && d.profiles.size() > 1) {
			String label = d.profile.cuteName() + (d.profile.mode().isEmpty() ? "" : " (" + d.profile.mode() + ")") + " ▸";
			int w = font.width(label) + 10;
			addRenderableWidget(Button.builder(Component.literal(label), b -> {
				int i = d.profiles.indexOf(d.profile);
				module.switchProfile(entry, d.profiles.get((i + 1) % d.profiles.size()).id());
				rebuildWidgets();
			}).bounds(px + pw - PAD - 20 - w, py + 4, w, 16).build());
		}
	}

	@Override
	public void tick() {
		if (!hadData && entry.data != null) {
			rebuildWidgets();
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		hover = null;
		g.fill(0, 0, width, height, 0x90000000);
		g.fill(px, py, px + pw, py + ph, Theme.PANEL);
		g.fillGradient(px + 1, py + 1, px + pw - 1, py + 20, 0x22FFFFFF, 0x00FFFFFF);
		g.outline(px, py, pw, ph, Theme.BORDER);
		g.fill(px + PAD, py + 6, px + PAD + 2, py + 16, Theme.ACCENT);
		ProfileData d = entry.data;
		String title = d != null ? d.name : entry.name;
		g.text(font, title, px + PAD + 6, py + 7, Theme.TEXT, true);
		if (d != null && !Double.isNaN(d.skyblockLevel)) {
			g.text(font, "Level " + (int) d.skyblockLevel, px + PAD + 12 + font.width(title), py + 7, Theme.TEXT_DIM, true);
		}
		g.fill(px + 1, py + HEADER - 2, px + pw - 1, py + HEADER - 1, Theme.SEPARATOR);
		int top = py + HEADER + 4;
		if (d == null) {
			String msg = entry.error == null ? "Loading " + entry.name + "..." : entry.error;
			if ("no-key".equals(entry.error)) {
				noKey(g, top);
			} else {
				g.centeredText(font, msg, width / 2, top + 30, entry.error == null ? Theme.TEXT_DIM : 0xFFFF6060);
			}
			super.extractRenderState(g, mx, my, pt);
			return;
		}
		g.enableScissor(px + 1, top, px + pw - 1, py + ph - 1);
		switch (tab) {
			case 0 -> gear(g, d, top, mx, my);
			case 1 -> accessories(g, d, top, mx, my);
			case 2 -> stats(g, d, top);
			case 3 -> money(g, d, top);
			case 4 -> compare(g, d, top);
			case 5 -> counts(g, d.collections, true, "Collections", "turned off in API settings", top);
			case 6 -> minions(g, d, top);
			case 7 -> counts(g, d.bestiary, false, "Bestiary · " + TextUtil.formatNumber(d.bestiaryTotal) + " kills",
					"no kills yet", top);
			default -> garden(g, d, top);
		}
		g.disableScissor();
		super.extractRenderState(g, mx, my, pt);
		if (hover != null) {
			List<Component> lines = new ArrayList<>(hover.rawLore().size() + 1);
			lines.add(ItemStacks.legacy(hover.name()));
			for (String l : hover.rawLore()) {
				lines.add(ItemStacks.legacy(l));
			}
			g.setComponentTooltipForNextFrame(font, lines, mx, my);
		}
	}

	private void hidden(GuiGraphicsExtractor g, int y) {
		g.text(font, "This player turned off Inventory API access.", px + PAD, y, Theme.TEXT_DIM, true);
	}

	private void gear(GuiGraphicsExtractor g, ProfileData d, int y, int mx, int my) {
		if (d.inventoryHidden) {
			hidden(g, y);
			return;
		}
		int x = px + PAD;
		g.text(font, "Armor", x, y, Theme.TEXT_DIM, true);
		g.text(font, "Equipment", x + SLOT + 8, y, Theme.TEXT_DIM, true);
		for (int i = 0; i < 4; i++) {
			// Hypixel sends boots first: draw the helmet on top
			slot(g, at(d.armor, 3 - i), x, y + 10 + i * SLOT, mx, my);
			slot(g, at(d.equipment, i), x + SLOT + 8, y + 10 + i * SLOT, mx, my);
		}
		int nx = x + SLOT * 2 + 16;
		for (int i = 0; i < 4; i++) {
			Gear.Item it = at(d.armor, 3 - i);
			if (it != null) {
				g.text(font, ItemStacks.legacy(it.name()), nx, y + 15 + i * SLOT, Theme.TEXT, true);
			}
		}
		int hy = y + 10 + 4 * SLOT + 10;
		g.text(font, "Hotbar", x, hy, Theme.TEXT_DIM, true);
		for (int i = 0; i < 9; i++) {
			slot(g, at(d.inventory, i), x + i * SLOT, hy + 10, mx, my);
		}
		int iy = hy + 10 + SLOT + 8;
		g.text(font, "Inventory", x, iy, Theme.TEXT_DIM, true);
		for (int i = 9; i < Math.min(36, d.inventory.size()); i++) {
			int k = i - 9;
			slot(g, at(d.inventory, i), x + (k % 9) * SLOT, iy + 10 + (k / 9) * SLOT, mx, my);
		}
	}

	private void accessories(GuiGraphicsExtractor g, ProfileData d, int y, int mx, int my) {
		int x = px + PAD;
		int y0 = y - scroll;
		int cols = Math.max(1, (pw / 2 - PAD) / SLOT);
		if (d.inventoryHidden) {
			hidden(g, y0);
		} else {
			g.text(font, "Accessories (" + d.accessories.size() + ")", x, y0, Theme.TEXT_DIM, true);
			for (int i = 0; i < d.accessories.size(); i++) {
				slot(g, d.accessories.get(i), x + (i % cols) * SLOT, y0 + 10 + (i / cols) * SLOT, mx, my);
			}
		}
		int rx = px + pw / 2 + 4;
		g.text(font, "Pets (" + d.pets.size() + ")", rx, y0, Theme.TEXT_DIM, true);
		int py2 = y0 + 12;
		for (ProfileData.Pet p : d.pets) {
			String line = "§7[Lv" + p.level() + "] " + rarityColor(p.tier()) + p.displayName() + (p.active() ? " §a✔" : "");
			g.text(font, ItemStacks.legacy(line), rx, py2, Theme.TEXT, true);
			py2 += 10;
		}
	}

	private void stats(GuiGraphicsExtractor g, ProfileData d, int y) {
		int x = px + PAD;
		int y0 = y - scroll;
		int ly = y0;
		if (d.skillsHidden) {
			g.text(font, "Skills: turned off in API settings", x, ly, Theme.TEXT_DIM, true);
			ly += 12;
		} else {
			g.text(font, "Skill average  " + one(d.skillAverage), x, ly, Theme.ACCENT, true);
			ly += 12;
			for (Map.Entry<Skill, Double> e : d.skills.entrySet()) {
				if (e.getKey() == Skill.SOCIAL) {
					continue;
				}
				row(g, e.getKey().displayName, one(e.getValue()), x, ly, pw / 2 - PAD * 2);
				ly += 10;
			}
		}
		ly += 4;
		if (d.fairySouls >= 0) {
			row(g, "Fairy souls", String.valueOf(d.fairySouls), x, ly, pw / 2 - PAD * 2);
		}

		int rx = px + pw / 2 + 4;
		int rw = pw / 2 - PAD - 4;
		int ry = y0;
		g.text(font, "Catacombs  " + one(d.cataLevel), rx, ry, Theme.ACCENT, true);
		ry += 12;
		for (Map.Entry<String, Double> e : d.classes.entrySet()) {
			String name = e.getKey() + (e.getKey().equals(d.selectedClass) ? " ✔" : "");
			row(g, name, one(e.getValue()), rx, ry, rw);
			ry += 10;
		}
		if (d.secrets >= 0) {
			row(g, "Secrets", TextUtil.formatNumber(d.secrets), rx, ry, rw);
			ry += 10;
		}
		ry += 6;
		g.text(font, "Slayers", rx, ry, Theme.ACCENT, true);
		ry += 12;
		for (ProfileData.Slayer s : d.slayers) {
			row(g, s.type().bossName.split(" ")[0], "Lv" + s.level() + "  " + TextUtil.formatCompact(s.xp()), rx, ry, rw);
			ry += 10;
		}
		ry += 6;
		if (d.hotmLevel > 0) {
			row(g, "Heart of the Mountain", "Lv" + d.hotmLevel, rx, ry, rw);
			ry += 10;
			if (d.mithrilPowder >= 0) {
				row(g, " Mithril powder", TextUtil.formatCompact(d.mithrilPowder), rx, ry, rw);
				ry += 10;
			}
			if (d.gemstonePowder >= 0) {
				row(g, " Gemstone powder", TextUtil.formatCompact(d.gemstonePowder), rx, ry, rw);
				ry += 10;
			}
			if (d.glacitePowder >= 0) {
				row(g, " Glacite powder", TextUtil.formatCompact(d.glacitePowder), rx, ry, rw);
			}
		}
	}

	private void money(GuiGraphicsExtractor g, ProfileData d, int y) {
		int x = px + PAD;
		int w = pw - PAD * 2;
		double[] nw = d.netWorth(ItemValue::sellById);
		int ly = y;
		row(g, "Purse", coins(d.purse), x, ly, w);
		ly += 12;
		row(g, "Bank", d.bankHidden ? "hidden" : coins(d.bank), x, ly, w);
		ly += 12;
		if (!Double.isNaN(d.personalBank)) {
			row(g, "Personal bank", coins(d.personalBank), x, ly, w);
			ly += 12;
		}
		row(g, "Items (armor, equipment, inventory, accessories)", d.inventoryHidden ? "hidden" : coins(nw[1]), x, ly, w);
		ly += 16;
		g.fill(x, ly - 3, x + w, ly - 2, Theme.SEPARATOR);
		g.text(font, "Net worth (rough)", x, ly, Theme.ACCENT, true);
		String total = coins(nw[2]);
		g.text(font, total, x + w - font.width(total), ly, Theme.ACCENT, true);
		ly += 16;
		g.text(font, "Pets, storage, wardrobe and the ender chest aren't counted.", x, ly, Theme.TEXT_DISABLED, true);
	}

	/** Two columns of name -> number, biggest first; ids become item names when {@code items}. */
	private void counts(GuiGraphicsExtractor g, Map<String, Long> map, boolean items, String title, String empty, int y) {
		int x = px + PAD;
		int y0 = y - scroll;
		g.text(font, title + " (" + map.size() + ")", x, y0, Theme.ACCENT, true);
		if (map.isEmpty()) {
			g.text(font, empty, x, y0 + 14, Theme.TEXT_DIM, true);
			return;
		}
		int colW = (pw - PAD * 3) / 2;
		int i = 0;
		for (Map.Entry<String, Long> e : map.entrySet()) {
			int cx = x + (i % 2) * (colW + PAD);
			int cy = y0 + 14 + (i / 2) * 10;
			if (cy > py + ph) {
				break;
			}
			if (cy > y - 10) {
				row(g, items ? itemName(e.getKey()) : mobName(e.getKey()), TextUtil.formatCompact(e.getValue()), cx, cy, colW);
			}
			i++;
		}
	}

	private static String itemName(String id) {
		var it = ItemRepository.db().byId(id);
		return it != null ? TextUtil.clean(it.name) : ProfileData.words(id.replace(':', '_'));
	}

	/** "zombie_1" -> "Zombie 1". */
	private static String mobName(String id) {
		return ProfileData.words(id);
	}

	private void minions(GuiGraphicsExtractor g, ProfileData d, int y) {
		int x = px + PAD;
		int y0 = y - scroll;
		g.text(font, "Minions · " + d.uniqueMinions + " unique tiers crafted", x, y0, Theme.ACCENT, true);
		if (d.minions.isEmpty()) {
			g.text(font, "None crafted (or turned off in API settings)", x, y0 + 14, Theme.TEXT_DIM, true);
			return;
		}
		int colW = (pw - PAD * 4) / 3;
		int i = 0;
		for (Map.Entry<String, Integer> e : d.minions.entrySet()) {
			int cx = x + (i % 3) * (colW + PAD);
			int cy = y0 + 14 + (i / 3) * 10;
			if (cy > py + ph) {
				break;
			}
			if (cy > y - 10) {
				row(g, ProfileData.words(e.getKey()), roman(e.getValue()), cx, cy, colW);
			}
			i++;
		}
	}

	private void garden(GuiGraphicsExtractor g, ProfileData d, int y) {
		int x = px + PAD;
		int w = pw - PAD * 2;
		var gd = module.garden(entry);
		if (gd == null) {
			g.text(font, "Loading the Garden...", x, y, Theme.TEXT_DIM, true);
			return;
		}
		if (!gd.found) {
			g.text(font, "No Garden on this profile (or Hypixel didn't answer).", x, y, Theme.TEXT_DIM, true);
			return;
		}
		int ly = y - scroll;
		g.text(font, "Garden level " + gd.level, x, ly, Theme.ACCENT, true);
		ly += 14;
		if (gd.plots >= 0) {
			row(g, "Plots unlocked", gd.plots + " / 24", x, ly, w / 2);
			ly += 10;
		}
		if (gd.visitorsServed >= 0) {
			row(g, "Visitors served", TextUtil.formatNumber(gd.visitorsServed), x, ly, w / 2);
			ly += 10;
		}
		if (gd.uniqueVisitors >= 0) {
			row(g, "Unique visitors", String.valueOf(gd.uniqueVisitors), x, ly, w / 2);
			ly += 10;
		}
		ly += 6;
		int top2 = ly;
		g.text(font, "Crop upgrades", x, ly, Theme.ACCENT, true);
		ly += 12;
		for (Map.Entry<String, Integer> e : gd.cropUpgrades.entrySet()) {
			row(g, ProfileData.words(e.getKey()), String.valueOf(e.getValue()), x, ly, w / 2 - PAD);
			ly += 10;
		}
		int rx = x + w / 2 + PAD;
		int ry = top2;
		g.text(font, "Composter upgrades", rx, ry, Theme.ACCENT, true);
		ry += 12;
		for (Map.Entry<String, Integer> e : gd.composter.entrySet()) {
			row(g, ProfileData.words(e.getKey()), String.valueOf(e.getValue()), rx, ry, w / 2 - PAD);
			ry += 10;
		}
	}

	private static String roman(int n) {
		String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII"};
		return n >= 0 && n < r.length ? r[n] : String.valueOf(n);
	}

	/** Cached diff list: rebuilt only when either side's data object changes. */
	private List<ProfileCompare.Diff> diffs = List.of();
	private ProfileData diffMe;
	private ProfileData diffThem;

	private void compare(GuiGraphicsExtractor g, ProfileData d, int y) {
		int x = px + PAD;
		int w = pw - PAD * 2;
		String myName = minecraft.getUser().getName();
		if (d.name.equalsIgnoreCase(myName)) {
			g.text(font, "This is your own profile. Open someone else's with /pv <name>.", x, y, Theme.TEXT_DIM, true);
			return;
		}
		ProfileViewerModule.Entry me = module.lookup(myName, false);
		if (me.data == null) {
			g.text(font, me.error == null ? "Loading your profile..." : "Your profile: " + me.error, x, y, Theme.TEXT_DIM, true);
			return;
		}
		if (me.data != diffMe || d != diffThem) {
			diffMe = me.data;
			diffThem = d;
			diffs = ProfileCompare.compare(me.data, d, ItemValue::sellById);
		}
		int colThem = x + w;
		int colMe = x + w - 90;
		int y0 = y - scroll;
		g.text(font, "Biggest differences first (" + diffs.size() + ")", x, y0, Theme.ACCENT, true);
		g.text(font, "You", colMe - font.width("You"), y0, Theme.TEXT_DIM, true);
		g.text(font, d.name, colThem - font.width(d.name), y0, Theme.TEXT_DIM, true);
		int ly = y0 + 14;
		if (diffs.isEmpty()) {
			g.text(font, "No differences found (or the other parts are hidden).", x, ly, Theme.TEXT_DIM, true);
		}
		for (ProfileCompare.Diff df : diffs) {
			boolean gear = df.group() == ProfileCompare.Group.GEAR && !df.label().equals("Accessories") && !df.label().equals("Pets");
			int good = 0xFF6BE36B;
			int bad = 0xFFFF7070;
			int cMe = df.mine() == df.theirs() ? Theme.TEXT : df.theyAreAhead() ? bad : good;
			int cThem = df.mine() == df.theirs() ? Theme.TEXT : df.theyAreAhead() ? good : bad;
			g.text(font, df.group().label, x, ly, Theme.TEXT_DISABLED, true);
			g.text(font, df.label(), x + 46, ly, Theme.TEXT_DIM, true);
			if (gear) {
				// item names are long: their own line under the label
				ly += 10;
				g.text(font, "you: " + df.mineText(), x + 46, ly, cMe, true);
				String t = df.theirsText();
				g.text(font, t, colThem - font.width(t), ly, cThem, true);
			} else {
				g.text(font, df.mineText(), colMe - font.width(df.mineText()), ly, cMe, true);
				g.text(font, df.theirsText(), colThem - font.width(df.theirsText()), ly, cThem, true);
			}
			ly += 12;
		}
	}

	private void row(GuiGraphicsExtractor g, String label, String value, int x, int y, int w) {
		g.text(font, label, x, y, Theme.TEXT_DIM, true);
		g.text(font, value, x + w - font.width(value), y, Theme.TEXT, true);
	}

	private void slot(GuiGraphicsExtractor g, Gear.Item it, int x, int y, int mx, int my) {
		g.fill(x, y, x + SLOT - 1, y + SLOT - 1, Theme.CARD);
		if (it == null) {
			return;
		}
		ItemStack st = ItemStacks.forId(ItemRepository.db(), it.id().isEmpty() ? "PAPER" : it.id(), it.count());
		g.item(st, x + 1, y + 1);
		g.itemDecorations(font, st, x + 1, y + 1);
		if (mx >= x && mx < x + SLOT - 1 && my >= y && my < y + SLOT - 1) {
			g.fill(x, y, x + SLOT - 1, y + SLOT - 1, 0x40FFFFFF);
			hover = it;
		}
	}

	private static Gear.Item at(List<Gear.Item> list, int i) {
		return i >= 0 && i < list.size() ? list.get(i) : null;
	}

	private static String one(double v) {
		return Double.isNaN(v) ? "?" : String.format(java.util.Locale.ROOT, "%.1f", v);
	}

	private static String coins(double v) {
		return Double.isNaN(v) ? "?" : TextUtil.formatCompact(v);
	}

	static String rarityColor(String tier) {
		return switch (tier) {
			case "UNCOMMON" -> "§a";
			case "RARE" -> "§9";
			case "EPIC" -> "§5";
			case "LEGENDARY" -> "§6";
			case "MYTHIC" -> "§d";
			default -> "§f";
		};
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		scroll = Math.max(0, Math.min(2000, scroll - (int) (sy * 12)));
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	public int tabForTest() {
		return tab;
	}

	public void tabForTest(int t) {
		tab = t;
		rebuildWidgets();
	}

	public ProfileViewerModule.Entry entryForTest() {
		return entry;
	}

	/** Without a key: recent auctions and bids from Coflnet (public), plus how to see everything. */
	private void noKey(GuiGraphicsExtractor g, int top) {
		int x = px + PAD + 4;
		int y = top + 4;
		int bottom = py + ph - 4;
		if (entry.auctions == null && entry.publicError == null) {
			g.centeredText(font, "Loading " + entry.name + "'s auctions...", width / 2, top + 30, Theme.TEXT_DIM);
		} else if (entry.publicError != null) {
			g.centeredText(font, entry.publicError, width / 2, top + 30, 0xFFFF6060);
		} else {
			int colW = (pw - PAD * 3) / 2;
			tradeList(g, "Recent auctions", entry.auctions, false, x, y, colW, bottom - 26);
			tradeList(g, "Recent bids", entry.bids, true, x + colW + PAD, y, colW, bottom - 26);
		}
		g.text(font, "Auction data: sky.coflnet.com", x, bottom - 22, Theme.TEXT_DISABLED, true);
		g.text(font, "Gear, skills and money need your own key: /polychrome apikey <key> (developer.hypixel.net)",
				x, bottom - 11, Theme.TEXT_DISABLED, true);
	}

	private void tradeList(GuiGraphicsExtractor g, String title, java.util.List<dev.senlxng.skyblockmod.profile.PublicTrades.Trade> list,
			boolean bids, int x, int y, int w, int bottom) {
		g.text(font, title, x, y, Theme.TEXT, true);
		y += 14;
		if (list == null || list.isEmpty()) {
			g.text(font, "None found", x, y, Theme.TEXT_DISABLED, true);
			return;
		}
		for (var t : list) {
			if (y + 20 > bottom) {
				break;
			}
			String price = TextUtil.formatCompact(bids && t.ownBid() > 0 ? t.ownBid() : t.price()) + (t.bin() ? " BIN" : "");
			String name = font.plainSubstrByWidth(t.item(), w - font.width(price) - 6);
			g.text(font, name, x, y, Theme.TEXT_DIM, true);
			g.text(font, price, x + w - font.width(price), y, 0xFFFFD45A, true);
			g.text(font, t.end().replace('T', ' '), x + 6, y + 9, Theme.TEXT_DISABLED, true);
			y += 20;
		}
	}
}

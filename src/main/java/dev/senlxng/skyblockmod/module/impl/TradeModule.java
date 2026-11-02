package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.economy.TradeText;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.price.StackValue;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.SideBox;
import dev.senlxng.skyblockmod.ui.Theme;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Lowball check: in a trade window, what each side is worth (items at bazaar sell / lowest
 * BIN, coins as coins) and whether you'd get much less than you give. Only shows numbers;
 * accepting or not is up to you.
 */
public final class TradeModule extends Module implements ScreenListener, TickListener {
	private final NumberSetting percent = add(new NumberSetting(
			"percent", "Lowball at", "Warn when you'd get this much less than you give", 20, 5, 80, 5, "%"));

	private final TextBoxElement box = new TextBoxElement("trade", "Trade", 0f, 0f, "Trade");
	private final String[] lines = new String[5];
	private AbstractContainerScreen<?> open;
	private String partner = "";
	private TradeText.Verdict verdict = TradeText.Verdict.UNKNOWN;
	private int ticks;

	{
		box.backgroundAlpha = 230;
	}

	public TradeModule() {
		super("trade", "Lowball Check", "In trades: what both sides are worth, and a warning when you're lowballed",
				Category.ECONOMY);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		open = null;
		box.clear();
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen s, int width, int height) {
		if (!(s instanceof AbstractContainerScreen<?> cs)) {
			return;
		}
		// Only colour codes removed: TextUtil.clean would squeeze the spaces that mark a trade title
		String title = s.getTitle().getString().replaceAll("§.", "");
		if (!TradeText.isTrade(title)) {
			return;
		}
		open = cs;
		partner = TradeText.partner(title);
		ticks = 9;
		ScreenEvents.afterExtract(s).register((x, g, mx, my, pt) -> SideBox.draw(g, mc.font, cs, box));
	}

	@Override
	public void onTick(Minecraft mc) {
		if (open == null) {
			return;
		}
		if (mc.gui.screen() != open) {
			open = null;
			box.clear();
			return;
		}
		if (++ticks % 10 == 0) {
			read(mc);
		}
	}

	/** Values both sides of the open trade (also the smoke test's way in). */
	public void read(Minecraft mc) {
		double give = 0;
		double get = 0;
		int unpricedGive = 0;
		int unpricedGet = 0;
		for (Slot s : open.getMenu().slots) {
			if (s.container instanceof Inventory || !s.hasItem()) {
				continue;
			}
			boolean mine = TradeText.yourSide(s.index);
			boolean theirs = TradeText.theirSide(s.index);
			if (!mine && !theirs) {
				continue;
			}
			ItemStack st = s.getItem();
			double v = TradeText.coins(TextUtil.clean(st.getHoverName().getString()));
			if (Double.isNaN(v)) {
				if (dev.senlxng.skyblockmod.price.ItemKeyReader.read(st) == null) {
					continue; // menu filler (glass panes, buttons) isn't a SkyBlock item
				}
				v = StackValue.of(st);
			}
			if (Double.isNaN(v)) {
				if (mine) {
					unpricedGive++;
				} else {
					unpricedGet++;
				}
				continue;
			}
			if (mine) {
				give += v;
			} else {
				get += v;
			}
		}
		verdict = TradeText.verdict(give, get, percent.get());
		int n = 0;
		lines[n++] = "Trade" + (partner.isEmpty() ? "" : " with " + partner);
		lines[n++] = "You give " + TextUtil.formatCompact(give) + (unpricedGive > 0 ? " (+" + unpricedGive + " unpriced)" : "");
		lines[n++] = "You get " + TextUtil.formatCompact(get) + (unpricedGet > 0 ? " (+" + unpricedGet + " unpriced)" : "");
		double diff = give > 0 ? (get - give) / give * 100 : 0;
		lines[n++] = switch (verdict) {
			case LOWBALL -> String.format(java.util.Locale.ROOT, "Lowball! You get %.0f%% less", -diff);
			case OVERPAY -> String.format(java.util.Locale.ROOT, "They give %.0f%% more", diff);
			case FAIR -> String.format(java.util.Locale.ROOT, "Fair (%+.0f%%)", diff);
			case UNKNOWN -> "Put items in to compare";
		};
		box.accent = verdict == TradeText.Verdict.LOWBALL ? 0xFFFF5050 : verdict == TradeText.Verdict.UNKNOWN ? Theme.ACCENT : 0xFF55FF55;
		box.setLines(lines, n, mc.font);
	}

	public TradeText.Verdict verdictForTest() {
		return verdict;
	}

	public TextBoxElement boxForTest() {
		return box;
	}
}

package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.bazaar.BazaarOrders;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.itemlist.ItemRepository;
import dev.senlxng.skyblockmod.itemlist.SkyItem;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.price.PriceFormat;
import dev.senlxng.skyblockmod.price.PriceKeys;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.ui.Theme;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * M13: a movable window with your active bazaar orders: amount, price, how much is filled,
 * and whether someone outbid / undercut you (checked against public bazaar prices).
 * Learned from the Manage Orders menu and Hypixel's bazaar chat lines; saved between sessions.
 *
 * <p>Toggle it from the button we add to Bazaar menus (it only changes this window, it never
 * clicks anything in the menu), a key, or the settings.
 */
public final class BazaarOrdersModule extends Module implements TickListener, MessageListener, ScreenListener {
	private static final int MAX_LINES = 2 + BazaarOrders.MAX;
	private final BooleanSetting visible = add(new BooleanSetting(
			"visible", "Show window", "Show the orders window (the button in Bazaar menus and the key flip this)", true));
	private final KeySetting toggleKey = add(new KeySetting(
			"toggle_key", "Toggle key", "Shows or hides the window while playing (no screen open)", KeySetting.NONE));
	private final BooleanSetting menuButton = add(new BooleanSetting(
			"menu_button", "Button in Bazaar menus", "A small \"Orders\" button above Bazaar menus to show/hide the window", true));
	private final BooleanSetting inMenus = add(new BooleanSetting(
			"in_menus", "Show over Bazaar menus", "Also draw the window on top of Bazaar menus", true));
	private final BooleanSetting outbid = add(new BooleanSetting(
			"outbid", "Outbid check", "Mark orders someone has outbid or undercut (public bazaar prices)", true));
	private final BooleanSetting skyblockOnly = add(new BooleanSetting(
			"skyblock_only", "Only on SkyBlock", "Hide the window outside SkyBlock", true));
	private final NumberSetting opacity = add(new NumberSetting(
			"opacity", "Background", "Background opacity", 63, 0, 100, 1, "%"));
	private final ColorSetting accent = add(new ColorSetting(
			"accent", "Accent colour", "Colour of the bar on the left", Theme.ACCENT));

	private final TextBoxElement hud = addHud(new TextBoxElement("bazaar_orders", "Bazaar Orders", 0f, 0.05f,
			"Bazaar Orders (2)", "§aBUY §f64x Enchanted Diamond §7@ §61.3k §e50%",
			"§6SELL §f160x Enchanted Gold §7@ §6880 §c✖ Undercut"));

	private final BazaarOrders orders = new BazaarOrders();
	private final String[] buf = new String[MAX_LINES];
	private int builtVersion = -1;
	private int builtPrices = -1;
	private int builtStamp = -1;
	private boolean keyWasDown;
	private int tickCounter;

	public BazaarOrdersModule() {
		super("bazaar_orders", "Bazaar Orders",
				"A movable window with your active bazaar orders, filled amounts and outbid warnings", Category.ITEMS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		builtVersion = -1;
		keyWasDown = true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
	}

	// ------------------------------------------------------------------ data in

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (!actionBar && orders.onChat(message.getString())) {
			dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.BAZAAR_CHAT);
			ConfigManager.markDirty();
		}
	}

	/** True for Hypixel's Bazaar menus (opened from the NPC or /bz). */
	private static boolean isBazaarScreen(Screen screen) {
		return screen instanceof AbstractContainerScreen<?> && screen.getTitle().getString().contains("Bazaar");
	}

	private static boolean isOrdersScreen(Screen screen) {
		return screen instanceof AbstractContainerScreen<?> && screen.getTitle().getString().contains("Bazaar Orders");
	}

	/** Reads every order in the open Manage Orders menu. Returns false while it's still empty (loading). */
	private boolean readMenu(AbstractContainerScreen<?> screen) {
		List<BazaarOrders.Order> found = new ArrayList<>();
		int nonEmpty = 0;
		for (Slot slot : screen.getMenu().slots) {
			if (slot.container instanceof Inventory) {
				continue; // the player's own inventory below the menu
			}
			ItemStack stack = slot.getItem();
			if (stack.isEmpty()) {
				continue;
			}
			nonEmpty++;
			List<String> lore = new ArrayList<>();
			ItemLore l = stack.get(DataComponents.LORE);
			if (l != null) {
				for (Component c : l.lines()) {
					lore.add(c.getString());
				}
			}
			BazaarOrders.Order o = BazaarOrders.parseMenuItem(stack.getHoverName().getString(), lore);
			if (o != null) {
				found.add(o);
			}
		}
		if (nonEmpty == 0) {
			return false; // Hypixel hasn't sent the items yet
		}
		if (!found.isEmpty()) {
			dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.BAZAAR_MENU);
		}
		int before = orders.version();
		orders.replaceAll(found);
		if (orders.version() != before) {
			ConfigManager.markDirty();
		}
		return true;
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		if (!isBazaarScreen(screen)) {
			return;
		}
		AbstractContainerScreen<?> container = (AbstractContainerScreen<?>) screen;
		if (menuButton.get()) {
			int left = dev.senlxng.skyblockmod.ui.ContainerAccess.leftPos(container);
			int top = dev.senlxng.skyblockmod.ui.ContainerAccess.topPos(container);
			Button button = Button.builder(buttonLabel(), b -> {
				visible.set(!visible.get());
				b.setMessage(buttonLabel());
			}).bounds(left, Math.max(2, top - 16), 72, 14).build();
			Screens.getWidgets(screen).add(button);
		}
		ScreenEvents.afterExtract(screen).register((s, g, mx, my, pt) -> {
			if (isEnabled() && inMenus.get() && hud.hasContent()) {
				hud.renderPlaced(g, mc.font, false); // on top of the menu, not blurred behind it
			}
		});
	}

	private Component buttonLabel() {
		return Component.literal("Orders: " + (visible.get() ? "On" : "Off"));
	}

	// ------------------------------------------------------------------ window

	@Override
	public void onTick(Minecraft mc) {
		Screen screen = mc.gui.screen();
		if (toggleKey.isBound()) {
			boolean down = screen == null && InputConstants.isKeyDown(mc.getWindow(), toggleKey.get());
			if (down && !keyWasDown) {
				visible.set(!visible.get());
			}
			keyWasDown = down;
		}
		if (++tickCounter < 10) {
			return;
		}
		tickCounter = 0;
		if (isOrdersScreen(screen)) {
			readMenu((AbstractContainerScreen<?>) screen);
		}
		hud.backgroundAlpha = (int) Math.round(opacity.get() * 2.55);
		hud.accent = accent.get();
		// Hidden in dungeons: the dungeon map uses that corner there
		boolean show = visible.get() && !orders.list().isEmpty() && (!skyblockOnly.get() || SkyblockContext.onSkyblock())
				&& !dev.senlxng.skyblockmod.dungeon.DungeonState.inDungeon();
		if (!show) {
			hud.clear();
			builtVersion = -1;
			return;
		}
		int prices = PriceService.version();
		int stamp = outbid.get() ? 1 : 0;
		if (orders.version() != builtVersion || prices != builtPrices || stamp != builtStamp) {
			builtVersion = orders.version();
			builtPrices = prices;
			builtStamp = stamp;
			int n = buildLines();
			hud.setLines(buf, n, mc.font);
		}
	}

	private int buildLines() {
		List<BazaarOrders.Order> list = orders.list();
		int n = 0;
		buf[n++] = "Bazaar Orders (" + list.size() + ")";
		// What's waiting in filled (or partly filled) orders: coins from sales, items from buys
		double coins = 0;
		long items = 0;
		for (BazaarOrders.Order o : list) {
			if (o.type() == BazaarOrders.Type.SELL) {
				coins += o.filled() * o.price();
			} else {
				items += o.filled();
			}
		}
		if (coins > 0 || items > 0) {
			buf[n++] = "§7To claim: " + (coins > 0 ? "§6" + PriceFormat.coins(coins, true) + " coins" : "")
					+ (coins > 0 && items > 0 ? " §7· " : "") + (items > 0 ? "§f" + items + " items" : "");
		}
		for (BazaarOrders.Order o : list) {
			if (n >= MAX_LINES) {
				break;
			}
			StringBuilder b = new StringBuilder(64);
			b.append(o.type() == BazaarOrders.Type.BUY ? "§aBUY " : "§6SELL ");
			b.append("§f").append(o.amount()).append("x ").append(o.item());
			b.append(" §7@ §6").append(PriceFormat.coins(o.price(), true));
			b.append(' ').append(status(o));
			buf[n++] = b.toString();
		}
		return n;
	}

	/** "✔ Filled", "✖ Outbid" / "✖ Undercut", "50%", or "" for a fresh order that's still best. */
	private String status(BazaarOrders.Order o) {
		if (o.isFilled()) {
			return "§a✔ Filled";
		}
		String state = o.filled() > 0 ? "§e" + (o.filled() * 100 / o.amount()) + "%" : "";
		if (outbid.get()) {
			SkyItem item = ItemRepository.db().byName(o.item());
			if (item != null) {
				String key = PriceKeys.build(item.id, null, null, -1, null, 0, null, 0).bazaar();
				if (key != null) {
					if (o.type() == BazaarOrders.Type.BUY) {
						// Highest buy order on the bazaar = what instant-selling pays
						double best = PriceService.bazaarSell(key);
						if (!Double.isNaN(best) && best > o.price() + 0.05) {
							state += (state.isEmpty() ? "" : " ") + "§c✖ Outbid";
						}
					} else {
						// Lowest sell offer = what instant-buying costs
						double best = PriceService.bazaarBuy(key);
						if (!Double.isNaN(best) && best < o.price() - 0.05) {
							state += (state.isEmpty() ? "" : " ") + "§c✖ Undercut";
						}
					}
				}
			}
		}
		return state;
	}

	// ------------------------------------------------------------------ saving

	@Override
	public void saveData(JsonObject out) {
		out.add("orders", orders.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		orders.fromJson(in.get("orders"));
	}

	// ------------------------------------------------------------------ smoke test

	public List<BazaarOrders.Order> ordersForTest() {
		return orders.list();
	}

	/** Window lines without colour codes (smoke test). */
	public List<String> windowLinesForTest() {
		int n = buildLines();
		List<String> out = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			out.add(buf[i].replaceAll("§.", ""));
		}
		return out;
	}

	public void clearForTest() {
		orders.clear();
		ConfigManager.markDirty();
	}

	public void setSkyblockOnly(boolean value) {
		skyblockOnly.set(value);
	}
}

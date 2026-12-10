package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.QuietLog;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.economy.AuctionPrices;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.font.TextFieldHelper;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.VarHandle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AH "Same as last" (0.5.15-alpha): on the sign where you type an auction's price, a button puts in
 * the price you used last, and a second one the last price for the same set (sell a Biohazard Helmet
 * for 1.2M, then the Boots' sign offers "Last Biohazard: 1,200,000"). The button only types the
 * number into the sign; you still press Done, so nothing is clicked or sent for you.
 */
public final class AuctionPriceModule extends Module implements ScreenListener {
	/** A sign that opens this soon after the Create Auction menu is its price sign. */
	private static final long SIGN_AFTER_MS = 10_000;
	/** Where the item you are selling sits in the Create (BIN) Auction menu. */
	private static final int ITEM_SLOT = 13;

	private static final VarHandle SIGN_MESSAGES = signField("messages", String[].class);
	private static final VarHandle SIGN_LINE = signField("line", int.class);
	private static final VarHandle SIGN_FIELD = signField("signField", TextFieldHelper.class);
	private static final MethodHandle SET_MESSAGE = setMessage();

	private final BooleanSetting sameSet = add(new BooleanSetting("same_set", "Same set button",
			"Also a button with the last price you used for the same set (Biohazard Helmet -> Biohazard Boots)", true));

	private final AuctionPrices prices = new AuctionPrices();

	/** When the Create Auction menu was last open (0 = another menu came after it). */
	private long createSeenAt;
	/** Kind of the item in the Create Auction menu ("" if unknown). */
	private String kind = "";
	/** The price sign that is open (kept so a resize still knows it), or null. */
	private AbstractSignEditScreen priceSign;
	private String signKind = "";
	private final List<Button> buttons = new ArrayList<>(2);
	private final List<String> fills = new ArrayList<>(2);

	public AuctionPriceModule() {
		super("ah_same_price", "AH Same as Last",
				"A \"Same as last\" button on the auction price sign, so items of the same kind don't need the price typed again",
				Category.ECONOMY);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	private static VarHandle signField(String name, Class<?> type) {
		try {
			return MethodHandles.privateLookupIn(AbstractSignEditScreen.class, MethodHandles.lookup())
					.findVarHandle(AbstractSignEditScreen.class, name, type);
		} catch (ReflectiveOperationException | RuntimeException e) {
			QuietLog.warnOnce("ah-sign-" + name, "AH Same as Last: can't read signs (" + name + ")", e);
			return null;
		}
	}

	private static MethodHandle setMessage() {
		try {
			return MethodHandles.privateLookupIn(AbstractSignEditScreen.class, MethodHandles.lookup())
					.findVirtual(AbstractSignEditScreen.class, "setMessage", MethodType.methodType(void.class, String.class));
		} catch (ReflectiveOperationException | RuntimeException e) {
			QuietLog.warnOnce("ah-sign-set", "AH Same as Last: typing into signs the simple way", e);
			return null;
		}
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		long now = System.currentTimeMillis();
		if (screen instanceof AbstractContainerScreen<?> cs) {
			if (AuctionPrices.isCreateMenu(TextUtil.clean(screen.getTitle().getString()))) {
				createSeenAt = now;
				kind = kindIn(cs);
				ScreenEvents.afterTick(screen).register(s -> {
					createSeenAt = System.currentTimeMillis();
					if ((mc.level == null ? 0 : mc.level.getGameTime()) % 10 == 0) {
						kind = kindIn(cs);
					}
				});
			} else {
				createSeenAt = 0; // another menu: a sign from there isn't the price sign
			}
			return;
		}
		if (!(screen instanceof AbstractSignEditScreen sign)) {
			return;
		}
		if (sign != priceSign) {
			if (createSeenAt == 0 || now - createSeenAt > SIGN_AFTER_MS) {
				return;
			}
			priceSign = sign;
			signKind = kind;
			createSeenAt = 0;
		}
		addButtons(mc, sign, width, height);
		ScreenEvents.remove(screen).register(this::signClosed);
		// A clicked button keeps focus, and Space would press it again: hand focus back to the sign
		ScreenMouseEvents.afterMouseClick(screen).register((s, e, consumed) -> {
			if (s.getFocused() instanceof Button b && buttons.contains(b)) {
				s.setFocused(null);
			}
			return consumed;
		});
	}

	/** The SkyBlock id's kind of the item being sold, or "". */
	private static String kindIn(AbstractContainerScreen<?> cs) {
		List<Slot> slots = cs.getMenu().slots;
		if (ITEM_SLOT < slots.size()) {
			String id = idOf(slots.get(ITEM_SLOT).getItem());
			if (id != null) {
				return AuctionPrices.kind(id);
			}
		}
		// Not where we expected: the first menu item that is a real SkyBlock item
		for (int k = 0; k < slots.size(); k++) {
			Slot s = slots.get(k);
			if (s.container instanceof Inventory) {
				break;
			}
			String id = idOf(s.getItem());
			if (id != null) {
				return AuctionPrices.kind(id);
			}
		}
		return "";
	}

	private static String idOf(ItemStack st) {
		if (st.isEmpty()) {
			return null;
		}
		CustomData data = st.get(DataComponents.CUSTOM_DATA);
		if (data == null || data.isEmpty()) {
			return null;
		}
		String id = data.copyTag().getStringOr("id", "");
		return id.isEmpty() ? null : id;
	}

	private void addButtons(Minecraft mc, AbstractSignEditScreen sign, int width, int height) {
		buttons.clear();
		fills.clear();
		String last = prices.last();
		if (last != null) {
			addButton(mc, "Same as last: " + TextUtil.formatNumber(Double.parseDouble(last)), last, sign);
		}
		String set = sameSet.get() ? prices.forKind(signKind) : null;
		if (set != null && !set.equals(last)) {
			addButton(mc, "Last " + AuctionPrices.kindName(signKind) + ": " + TextUtil.formatNumber(Double.parseDouble(set)), set, sign);
		}
		if (buttons.isEmpty()) {
			return;
		}
		// One row just above Done (vanilla's Done is at height/4 + 144); stacked if too wide
		int y = height / 4 + 120;
		int total = -4;
		for (Button b : buttons) {
			total += b.getWidth() + 4;
		}
		if (total <= width - 20) {
			int x = (width - total) / 2;
			for (Button b : buttons) {
				b.setPosition(x, y);
				x += b.getWidth() + 4;
			}
		} else {
			for (int k = 0; k < buttons.size(); k++) {
				Button b = buttons.get(k);
				b.setPosition((width - b.getWidth()) / 2, y - 24 * (buttons.size() - 1 - k));
			}
		}
		Screens.getWidgets(sign).addAll(buttons);
	}

	private void addButton(Minecraft mc, String label, String price, AbstractSignEditScreen sign) {
		int i = buttons.size();
		Button b = Button.builder(Component.literal(label), x -> fill(sign, i))
				.bounds(0, 0, mc.font.width(label) + 12, 20).build();
		buttons.add(b);
		fills.add(price);
	}

	/** Puts the price of button {@code i} on the sign's first line (the one Hypixel reads). */
	private void fill(AbstractSignEditScreen sign, int i) {
		if (isEnabled() && i < fills.size()) {
			put(sign, fills.get(i));
		}
	}

	private static void put(AbstractSignEditScreen sign, String text) {
		if (SIGN_MESSAGES == null) {
			return;
		}
		if (SIGN_LINE != null) {
			SIGN_LINE.set(sign, 0);
		}
		boolean done = false;
		if (SET_MESSAGE != null && SIGN_LINE != null) {
			try {
				SET_MESSAGE.invoke(sign, text); // also updates the sign as drawn
				done = true;
			} catch (Throwable t) {
				QuietLog.warnOnce("ah-sign-fill", "AH Same as Last: setMessage failed; writing the line directly", t);
			}
		}
		if (!done) {
			((String[]) SIGN_MESSAGES.get(sign))[0] = text;
		}
		if (SIGN_FIELD != null && SIGN_FIELD.get(sign) instanceof TextFieldHelper f) {
			f.setCursorToEnd();
		}
	}

	private void signClosed(Screen s) {
		if (s != priceSign) {
			return;
		}
		priceSign = null;
		buttons.clear();
		fills.clear();
		if (SIGN_MESSAGES == null) {
			return;
		}
		// Hypixel reads the first line; if that isn't a price, the first line that is
		for (String line : (String[]) SIGN_MESSAGES.get(s)) {
			if (prices.remember(signKind, line)) {
				ConfigManager.markDirty();
				return;
			}
		}
	}

	@Override
	public void saveData(JsonObject out) {
		if (prices.last() != null) {
			out.addProperty("last", prices.last());
		}
		JsonObject kinds = new JsonObject();
		for (Map.Entry<String, String> e : prices.kinds().entrySet()) {
			kinds.addProperty(e.getKey(), e.getValue());
		}
		out.add("kinds", kinds);
	}

	@Override
	public void loadData(JsonObject in) {
		Map<String, String> kinds = new LinkedHashMap<>();
		if (in.has("kinds") && in.get("kinds").isJsonObject()) {
			for (Map.Entry<String, JsonElement> e : in.getAsJsonObject("kinds").entrySet()) {
				if (e.getValue().isJsonPrimitive()) {
					kinds.put(e.getKey(), e.getValue().getAsString());
				}
			}
		}
		prices.load(in.has("last") && in.get("last").isJsonPrimitive() ? in.get("last").getAsString() : null, kinds);
	}

	// ---- smoke test ----

	public AuctionPrices pricesForTest() {
		return prices;
	}

	/** Labels of the buttons on the open price sign. */
	public List<String> labelsForTest() {
		List<String> out = new ArrayList<>();
		for (Button b : buttons) {
			out.add(b.getMessage().getString());
		}
		return out;
	}

	/** True while a sign counts as the auction price sign. */
	public boolean priceSignOpenForTest() {
		return priceSign != null;
	}

	/** Types {@code text} on the open price sign's first line. */
	public void typeForTest(String text) {
		if (priceSign != null) {
			put(priceSign, text);
		}
	}

	/** The open price sign's first line. */
	public String firstLineForTest() {
		return priceSign == null || SIGN_MESSAGES == null ? null : ((String[]) SIGN_MESSAGES.get(priceSign))[0];
	}

	/** Presses button {@code i} the way a click does. */
	public void pressForTest(int i) {
		if (priceSign != null && i < fills.size()) {
			fill(priceSign, i);
		}
	}
}

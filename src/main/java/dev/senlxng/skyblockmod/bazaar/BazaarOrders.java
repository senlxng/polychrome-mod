package dev.senlxng.skyblockmod.bazaar;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.skyblock.TextUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The player's bazaar orders, learned from what the client already sees: the Manage Orders
 * menu (read whole whenever it's open) and Hypixel's "[Bazaar] ..." chat lines in between.
 * There's no public API for a player's own orders. Pure Java (plus Gson for saving).
 *
 * <p>Formats are written from known Hypixel text; anything that doesn't match is ignored.
 */
public final class BazaarOrders {
	public enum Type { BUY, SELL }

	/** One order. {@code price} is per unit. */
	public record Order(Type type, String item, int amount, int filled, double price) {
		public boolean isFilled() {
			return filled >= amount;
		}

		Order withFilled(int f) {
			return new Order(type, item, amount, Math.max(0, Math.min(amount, f)), price);
		}

		Order minus(int claimed) {
			return new Order(type, item, amount - claimed, Math.max(0, filled - claimed), price);
		}
	}

	public static final int MAX = 40;

	// ---- Chat (plain text, colour codes removed) ----
	private static final Pattern SETUP = Pattern.compile(
			"^\\[Bazaar] (Buy Order|Sell Offer) Setup! ([\\d,]+)x (.+?) for ([\\d,.]+) coins");
	private static final Pattern FILLED = Pattern.compile(
			"^\\[Bazaar] Your (Buy Order|Sell Offer) for ([\\d,]+)x (.+?) was filled!");
	private static final Pattern CLAIM_BUY = Pattern.compile(
			"^\\[Bazaar] Claimed ([\\d,]+)x (.+?) worth ([\\d,.]+) coins bought for ([\\d,.]+) each!");
	private static final Pattern CLAIM_SELL = Pattern.compile(
			"^\\[Bazaar] Claimed ([\\d,.]+) coins from selling ([\\d,]+)x (.+?) at ([\\d,.]+) each!");
	private static final Pattern CANCEL_SELL = Pattern.compile(
			"^\\[Bazaar] Cancelled! Refunded ([\\d,]+)x (.+?) from cancelling Sell Offer!");
	private static final Pattern CANCEL_BUY = Pattern.compile(
			"^\\[Bazaar] Cancelled! Refunded ([\\d,.]+) coins from cancelling Buy Order!");

	// ---- Manage Orders menu items ----
	private static final Pattern MENU_NAME = Pattern.compile("^(BUY|SELL) (.+)$");
	private static final Pattern MENU_AMOUNT = Pattern.compile("^(?:Order|Offer) amount: ([\\d,]+)x");
	private static final Pattern MENU_FILLED = Pattern.compile("^Filled: ([\\d,]+)/([\\d,]+)");
	private static final Pattern MENU_PRICE = Pattern.compile("^Price per unit: ([\\d,.]+) coins");

	private final List<Order> orders = new ArrayList<>();
	private int version;

	public List<Order> list() {
		return Collections.unmodifiableList(orders);
	}

	/** Changes whenever the list changes (for caches and saving). */
	public int version() {
		return version;
	}

	public void clear() {
		if (!orders.isEmpty()) {
			orders.clear();
			version++;
		}
	}

	// ------------------------------------------------------------------ menu

	/** One item of the Manage Orders menu (plain name and lore lines), or null if it isn't an order. */
	public static Order parseMenuItem(String name, List<String> lore) {
		Matcher n = MENU_NAME.matcher(TextUtil.clean(name));
		if (!n.find()) {
			return null;
		}
		int amount = -1;
		int filled = 0;
		double price = Double.NaN;
		for (String raw : lore) {
			String line = TextUtil.clean(raw);
			Matcher m;
			if ((m = MENU_AMOUNT.matcher(line)).find()) {
				amount = (int) TextUtil.parseNumber(m.group(1), 0);
			} else if ((m = MENU_FILLED.matcher(line)).find()) {
				filled = (int) TextUtil.parseNumber(m.group(1), 0);
				if (amount < 0) {
					amount = (int) TextUtil.parseNumber(m.group(2), 0);
				}
			} else if ((m = MENU_PRICE.matcher(line)).find()) {
				price = TextUtil.parseNumber(m.group(1), 0);
			}
		}
		if (amount <= 0 || Double.isNaN(price)) {
			return null;
		}
		return new Order(Type.valueOf(n.group(1)), n.group(2).strip(), amount, Math.min(filled, amount), price);
	}

	/** The menu shows all orders: it replaces what we had. */
	public void replaceAll(List<Order> fromMenu) {
		List<Order> next = fromMenu.size() > MAX ? fromMenu.subList(0, MAX) : fromMenu;
		if (!orders.equals(next)) {
			orders.clear();
			orders.addAll(next);
			version++;
		}
	}

	// ------------------------------------------------------------------ chat

	/** Applies one chat line. Returns true if the list changed. */
	public boolean onChat(String rawLine) {
		String line = TextUtil.clean(rawLine);
		if (!line.startsWith("[Bazaar]")) {
			return false;
		}
		Matcher m;
		if ((m = SETUP.matcher(line)).find()) {
			int amount = (int) TextUtil.parseNumber(m.group(2), 0);
			double total = TextUtil.parseNumber(m.group(4), 0);
			if (amount <= 0 || orders.size() >= MAX) {
				return false;
			}
			orders.add(new Order(type(m.group(1)), m.group(3), amount, 0, total / amount));
			return changed();
		}
		if ((m = FILLED.matcher(line)).find()) {
			int i = find(type(m.group(1)), m.group(3), (int) TextUtil.parseNumber(m.group(2), 0), Double.NaN, true);
			if (i >= 0) {
				orders.set(i, orders.get(i).withFilled(orders.get(i).amount()));
				return changed();
			}
			return false;
		}
		if ((m = CLAIM_BUY.matcher(line)).find()) {
			return claim(Type.BUY, m.group(2), (int) TextUtil.parseNumber(m.group(1), 0), TextUtil.parseNumber(m.group(4), 0));
		}
		if ((m = CLAIM_SELL.matcher(line)).find()) {
			return claim(Type.SELL, m.group(3), (int) TextUtil.parseNumber(m.group(2), 0), TextUtil.parseNumber(m.group(4), 0));
		}
		if ((m = CANCEL_SELL.matcher(line)).find()) {
			int i = find(Type.SELL, m.group(2), -1, Double.NaN, false);
			if (i >= 0) {
				orders.remove(i);
				return changed();
			}
			return false;
		}
		if ((m = CANCEL_BUY.matcher(line)).find()) {
			// No item name in this message: pick the buy order whose unfilled part costs the refund
			double refund = TextUtil.parseNumber(m.group(1), 0);
			int best = -1;
			double bestDiff = Double.MAX_VALUE;
			for (int i = 0; i < orders.size(); i++) {
				Order o = orders.get(i);
				if (o.type() != Type.BUY) {
					continue;
				}
				double diff = Math.abs((o.amount() - o.filled()) * o.price() - refund);
				if (diff < bestDiff) {
					bestDiff = diff;
					best = i;
				}
			}
			if (best >= 0 && bestDiff <= Math.max(1, refund * 0.01)) {
				orders.remove(best);
				return changed();
			}
		}
		return false;
	}

	private boolean claim(Type type, String item, int claimed, double each) {
		int i = find(type, item, -1, each, false);
		if (i < 0 || claimed <= 0) {
			return false;
		}
		Order o = orders.get(i);
		if (claimed >= o.amount()) {
			orders.remove(i);
		} else {
			orders.set(i, o.minus(claimed));
		}
		return changed();
	}

	/**
	 * First order of this type and item (any case). {@code amount} < 0 and NaN price mean
	 * "any"; prices match within 0.1 coins. {@code unfilledOnly} skips filled orders.
	 */
	private int find(Type type, String item, int amount, double price, boolean unfilledOnly) {
		String key = item.strip().toLowerCase(Locale.ROOT);
		for (int i = 0; i < orders.size(); i++) {
			Order o = orders.get(i);
			if (o.type() == type && o.item().toLowerCase(Locale.ROOT).equals(key)
					&& (amount < 0 || o.amount() == amount)
					&& (Double.isNaN(price) || Math.abs(o.price() - price) < 0.1)
					&& (!unfilledOnly || !o.isFilled())) {
				return i;
			}
		}
		return -1;
	}

	private static Type type(String s) {
		return s.startsWith("Buy") ? Type.BUY : Type.SELL;
	}

	private boolean changed() {
		version++;
		return true;
	}

	// ------------------------------------------------------------------ saving

	public JsonArray toJson() {
		JsonArray a = new JsonArray();
		for (Order o : orders) {
			JsonObject j = new JsonObject();
			j.addProperty("type", o.type().name());
			j.addProperty("item", o.item());
			j.addProperty("amount", o.amount());
			j.addProperty("filled", o.filled());
			j.addProperty("price", o.price());
			a.add(j);
		}
		return a;
	}

	public void fromJson(JsonElement el) {
		orders.clear();
		if (el != null && el.isJsonArray()) {
			for (JsonElement e : el.getAsJsonArray()) {
				try {
					JsonObject j = e.getAsJsonObject();
					int amount = j.get("amount").getAsInt();
					if (amount > 0 && orders.size() < MAX) {
						orders.add(new Order(Type.valueOf(j.get("type").getAsString()), j.get("item").getAsString(),
								amount, Math.min(amount, j.get("filled").getAsInt()), j.get("price").getAsDouble()));
					}
				} catch (RuntimeException ignored) {
					// skip a broken entry, keep the rest
				}
			}
		}
		version++;
	}
}

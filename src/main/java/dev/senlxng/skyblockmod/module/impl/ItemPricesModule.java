package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.price.ItemKeyReader;
import dev.senlxng.skyblockmod.price.PriceFormat;
import dev.senlxng.skyblockmod.price.PriceKeys;
import dev.senlxng.skyblockmod.price.PriceService;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Spec 4.2: bazaar buy/sell, lowest BIN and average price at the bottom of SkyBlock item
 * tooltips. Hold Shift to multiply by the stack size.
 *
 * <p>Tooltips are rebuilt every frame while hovering, so: the item's price keys are cached
 * per stack, and the finished lines are cached until the item, stack size, Shift, prices or
 * settings change. A normal frame just adds the cached lines.
 */
public final class ItemPricesModule extends Module implements TickListener, TooltipListener {
	private static final PriceKeys NOT_SKYBLOCK = new PriceKeys("", null, null, null, null);

	private final BooleanSetting showBazaar = add(new BooleanSetting(
			"show_bazaar", "Bazaar price", "Instant buy / sell price from the bazaar", true));
	private final ChoiceSetting bazaarMode = add(new ChoiceSetting(
			"bazaar_mode", "Bazaar shows", "Which bazaar prices to show", 0, "Buy and sell", "Buy only", "Sell only"));
	private final BooleanSetting showLowestBin = add(new BooleanSetting(
			"show_lowest_bin", "Lowest BIN", "Cheapest Buy It Now auction right now", true));
	private final BooleanSetting showAverage = add(new BooleanSetting(
			"show_average", "Average price", "Typical recent auction price (Coflnet)", true));
	private final BooleanSetting showNpc = add(new BooleanSetting(
			"show_npc", "NPC sell price", "What an NPC pays for it (from Hypixel's item list)", true));
	private final BooleanSetting compact = add(new BooleanSetting(
			"compact", "Short numbers", "1.2M instead of 1,234,567", true));
	private final BooleanSetting shiftHint = add(new BooleanSetting(
			"shift_hint", "Shift hint", "Remind you that Shift shows the whole stack", true));

	// Price keys per stack. ItemStack uses identity equality, and weak keys let old stacks go.
	private final Map<ItemStack, PriceKeys> keyCache = new WeakHashMap<>();

	// The last tooltip we built, reused while nothing changes
	private PriceKeys lastKeys;
	private int lastCount;
	private boolean lastShift;
	private int lastVersion = -1;
	private int lastSettings;
	private final List<Component> lastLines = new ArrayList<>(4);
	private int settingsStamp;
	private int tickCounter;

	public ItemPricesModule() {
		super("item_prices", "Item Prices",
				"Bazaar, lowest BIN and average prices in item tooltips", Category.ITEMS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		PriceService.start();
		settingsStamp = stamp();
	}

	@Override
	protected void onDisable() {
		PriceService.stop();
		keyCache.clear();
		lastLines.clear();
		lastKeys = null;
	}

	@Override
	public void onTick(Minecraft mc) {
		// Off Hypixel, only fetch once to fill the cache; on Hypixel keep prices fresh
		PriceService.tick(SkyblockContext.onHypixel());
		if (++tickCounter >= 10) {
			tickCounter = 0;
			settingsStamp = stamp();
		}
	}

	/** Changes when any setting that affects the lines changes. */
	private int stamp() {
		int s = showBazaar.get() ? 1 : 0;
		s |= showLowestBin.get() ? 2 : 0;
		s |= showAverage.get() ? 4 : 0;
		s |= compact.get() ? 8 : 0;
		s |= shiftHint.get() ? 16 : 0;
		s |= showNpc.get() ? 64 : 0;
		return s | bazaarMode.index() << 7;
	}

	@Override
	public void onTooltip(ItemStack stack, List<Component> lines) {
		if (stack.isEmpty()) {
			return;
		}
		PriceKeys keys = keyCache.get(stack);
		if (keys == null) {
			PriceKeys read = ItemKeyReader.read(stack);
			keys = read == null ? NOT_SKYBLOCK : read;
			keyCache.put(stack, keys);
		}
		if (keys == NOT_SKYBLOCK) {
			return;
		}
		int count = stack.getCount();
		boolean shift = Minecraft.getInstance().hasShiftDown();
		int version = PriceService.version();
		if (!(keys.equals(lastKeys) && count == lastCount && shift == lastShift
				&& version == lastVersion && settingsStamp == lastSettings)) {
			lastLines.clear();
			build(keys, count, shift, lastLines);
			lastKeys = keys;
			lastCount = count;
			lastShift = shift;
			lastVersion = version;
			lastSettings = settingsStamp;
		}
		lines.addAll(lastLines);
	}

	/** The price lines for an item (used by the developer smoke test; tooltips use the cache). */
	public List<Component> linesFor(PriceKeys keys, int count, boolean shift) {
		List<Component> out = new ArrayList<>(4);
		build(keys, count, shift, out);
		return out;
	}

	private void build(PriceKeys keys, int count, boolean shift, List<Component> out) {
		boolean stackMode = shift && count > 1;
		int mult = stackMode ? count : 1;
		String times = stackMode ? " ×" + count : "";
		boolean c = compact.get();

		if (showBazaar.get()) {
			double buy = PriceService.bazaarBuy(keys.bazaar());
			double sell = PriceService.bazaarSell(keys.bazaar());
			int mode = bazaarMode.index();
			boolean wantBuy = mode != 2 && !Double.isNaN(buy);
			boolean wantSell = mode != 1 && !Double.isNaN(sell);
			if (wantBuy || wantSell) {
				MutableComponent line = label("Bazaar" + times + ": ");
				if (wantBuy) {
					line.append(dim("Buy ")).append(coins(buy * mult, c));
				}
				if (wantSell) {
					line.append(dim(wantBuy ? "  Sell " : "Sell ")).append(coins(sell * mult, c));
				}
				out.add(line);
			}
		}
		if (showLowestBin.get()) {
			double bin = PriceService.lowestBin(keys.lowestBin());
			if (!Double.isNaN(bin)) {
				MutableComponent line = label("Lowest BIN" + times + ": ").append(coins(bin * mult, c));
				if (keys.note() != null) {
					line.append(dim(" (" + keys.note() + ")"));
				}
				out.add(line);
			}
		}
		if (showAverage.get()) {
			double avg = PriceService.average(keys.average());
			if (!Double.isNaN(avg)) {
				out.add(label("Avg price" + times + ": ").append(coins(avg * mult, c)));
			}
		}
		if (showNpc.get() && !out.isEmpty()) {
			// Only next to a market price: the NPC price alone is rarely what you want
			var item = dev.senlxng.skyblockmod.itemlist.ItemRepository.db().byId(keys.id());
			if (item != null && item.npcSell > 0) {
				out.add(label("NPC sell" + times + ": ").append(coins(item.npcSell * mult, c)));
			}
		}
		if (shiftHint.get() && !stackMode && count > 1 && !out.isEmpty()) {
			out.add(Component.literal("Hold Shift for ×" + count).withStyle(ChatFormatting.DARK_GRAY));
		}
	}

	private static MutableComponent label(String text) {
		return Component.literal(text).withStyle(ChatFormatting.GRAY);
	}

	private static MutableComponent dim(String text) {
		return Component.literal(text).withStyle(ChatFormatting.GRAY);
	}

	private static MutableComponent coins(double v, boolean compact) {
		return Component.literal(PriceFormat.coins(v, compact)).withStyle(ChatFormatting.GOLD);
	}
}

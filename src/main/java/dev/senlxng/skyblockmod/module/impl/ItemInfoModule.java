package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.Polychrome;
import dev.senlxng.skyblockmod.QuietLog;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.iteminfo.EnchantData;
import dev.senlxng.skyblockmod.iteminfo.ItemInfo;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.ui.Theme;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * M10: a short summary of SkyBlock items. Tooltips get a compact enchant line (and,
 * optionally, the enchants an optimal setup still needs); a movable box shows the held
 * item's stats and enchants. Reads only the item data the client already has.
 *
 * <p>Each stack is read once (cached per stack, weak keys); tooltip lines are cached until
 * the settings change, the box is rebuilt only when the held stack changes.
 */
public final class ItemInfoModule extends Module implements TickListener, TooltipListener {
	private static final int WRAP = 220;     // tooltip / box line width in pixels
	private static final int MAX_BOX_LINES = 14;

	private final BooleanSetting tooltipEnchants = add(new BooleanSetting(
			"tooltip_enchants", "Enchants in tooltip", "A short enchant list under the item's description", true));
	private final BooleanSetting tooltipStats = add(new BooleanSetting(
			"tooltip_stats", "Stats in tooltip", "A one-line stat summary in the tooltip too", false));
	private final BooleanSetting showMissing = add(new BooleanSetting(
			"show_missing", "Show missing enchants", "List the enchants an optimal setup for this kind of"
					+ " item still needs (in tooltips and the box). The list is a starting point; see the README to change it", false));
	private final BooleanSetting heldBox = add(new BooleanSetting(
			"held_box", "Held item box", "A movable box with the stats and enchants of the item in your hand", true));
	private final BooleanSetting skyblockOnly = add(new BooleanSetting(
			"skyblock_only", "Only on SkyBlock", "Hide the box outside SkyBlock", true));
	private final NumberSetting opacity = add(new NumberSetting(
			"opacity", "Background", "Background opacity of the box", 63, 0, 100, 1, "%"));
	private final ColorSetting accent = add(new ColorSetting(
			"accent", "Accent colour", "Colour of the bar on the left of the box", Theme.ACCENT));

	private final TextBoxElement hud = addHud(new TextBoxElement("held_item", "Held Item", 1f, 1f,
			"Hyperion", "§cDmg +260  §cStr +150  §bInt +350", "§dUlt Wise 5 §8· §6Sharp 7 §8· §9Crit 6",
			"§cMissing: §7Prosec, Cleave"));

	/** Everything read from one stack. */
	private record Info(String name, List<ItemInfo.Stat> stats, List<ItemInfo.Enchant> enchants,
			List<String> missing, String type) {
	}

	private static final Info NONE = new Info("", List.of(), List.of(), List.of(), "");

	private EnchantData data;
	private final Map<ItemStack, Info> infoCache = new WeakHashMap<>();
	private final Map<ItemStack, List<Component>> tooltipCache = new WeakHashMap<>();
	private int settingsStamp = -1;
	private ItemStack lastHeld;
	private int lastHeldStamp = -1;
	private int tickCounter;
	private final String[] box = new String[MAX_BOX_LINES];

	public ItemInfoModule() {
		super("item_info", "Item Info",
				"Stats and a short enchant list for held and hovered items, optionally the missing enchants", Category.ITEMS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onEnable() {
		data = loadData();
		clearCaches();
	}

	@Override
	protected void onDisable() {
		clearCaches();
		hud.clear();
	}

	private void clearCaches() {
		infoCache.clear();
		tooltipCache.clear();
		lastHeld = null;
		lastHeldStamp = -1;
	}

	/** config/polychrome/item_info.json if the player made one, else the built-in file. */
	private static EnchantData loadData() {
		Path override = FabricLoader.getInstance().getConfigDir().resolve(Polychrome.MOD_ID).resolve("item_info.json");
		if (Files.isRegularFile(override)) {
			try (Reader r = Files.newBufferedReader(override, StandardCharsets.UTF_8)) {
				EnchantData d = EnchantData.parse(r);
				Polychrome.LOGGER.info("Item Info: using {}", override);
				return d;
			} catch (Exception e) {
				QuietLog.warnOnce("item-info-override", "Ignoring broken " + override + ", using the built-in list", e);
			}
		}
		try {
			return EnchantData.builtIn();
		} catch (Exception e) {
			QuietLog.warnOnce("item-info-data", "Item Info: built-in enchant data missing", e);
			return EnchantData.parse(new java.io.StringReader("{}"));
		}
	}

	private int stamp() {
		int s = tooltipEnchants.get() ? 1 : 0;
		s |= tooltipStats.get() ? 2 : 0;
		s |= showMissing.get() ? 4 : 0;
		return s;
	}

	// ------------------------------------------------------------------ reading

	private Info info(ItemStack stack) {
		Info info = infoCache.get(stack);
		if (info == null) {
			info = read(stack);
			infoCache.put(stack, info);
		}
		return info;
	}

	private Info read(ItemStack stack) {
		try {
			CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
			if (custom == null || custom.isEmpty()) {
				return NONE;
			}
			CompoundTag tag = custom.copyTag();
			if (tag.getStringOr("id", "").isEmpty()) {
				return NONE; // not a SkyBlock item
			}
			Map<String, Integer> levels = new HashMap<>();
			CompoundTag enchants = tag.getCompoundOrEmpty("enchantments");
			for (String key : enchants.keySet()) {
				levels.put(key, enchants.getIntOr(key, 0));
			}
			List<String> lore = new ArrayList<>();
			ItemLore l = stack.get(DataComponents.LORE);
			if (l != null) {
				for (Component c : l.lines()) {
					// Text can carry old "§" colour codes inside it; the parsers want plain text
					lore.add(c.getString().replaceAll("§.", ""));
				}
			}
			String type = ItemInfo.type(lore);
			List<ItemInfo.Stat> stats = ItemInfo.stats(lore);
			// Enchanted books list their enchants too, but "missing" makes no sense for them
			List<String> missing = type.isEmpty() ? List.of() : ItemInfo.missing(levels, type, data);
			if (stats.isEmpty() && levels.isEmpty()) {
				return NONE;
			}
			return new Info(stack.getHoverName().getString(), stats, ItemInfo.enchants(levels, data), missing, type);
		} catch (Throwable t) {
			QuietLog.warnOnce("item-info-read", "Item Info: could not read an item", t);
			return NONE;
		}
	}

	// ------------------------------------------------------------------ tooltip

	@Override
	public void onTooltip(ItemStack stack, List<Component> lines) {
		if (stack.isEmpty() || data == null) {
			return;
		}
		int s = stamp();
		if (s != settingsStamp) {
			settingsStamp = s;
			tooltipCache.clear();
		}
		List<Component> cached = tooltipCache.get(stack);
		if (cached == null) {
			cached = buildTooltip(info(stack));
			tooltipCache.put(stack, cached);
		}
		lines.addAll(cached);
	}

	private List<Component> buildTooltip(Info info) {
		if (info == NONE) {
			return List.of();
		}
		Font font = Minecraft.getInstance().font;
		List<Component> out = new ArrayList<>(4);
		if (tooltipStats.get() && !info.stats().isEmpty()) {
			List<String> parts = new ArrayList<>();
			for (ItemInfo.Stat st : info.stats()) {
				parts.add("§" + st.color() + st.label() + " " + st.value());
			}
			wrap(font, "§7Stats: ", parts, "  ", out);
		}
		if (tooltipEnchants.get() && !info.enchants().isEmpty()) {
			wrap(font, "§7Enchants: ", enchantParts(info), " §8· ", out);
		}
		if (showMissing.get() && !info.type().isEmpty()) {
			if (info.missing().isEmpty()) {
				out.add(Component.literal("✔ All optimal enchants").withStyle(ChatFormatting.GREEN));
			} else {
				List<String> parts = new ArrayList<>();
				for (String m : info.missing()) {
					parts.add("§7" + m);
				}
				wrap(font, "§cMissing: ", parts, "§8, ", out);
			}
		}
		return List.copyOf(out);
	}

	private static List<String> enchantParts(Info info) {
		List<String> parts = new ArrayList<>(info.enchants().size());
		for (ItemInfo.Enchant e : info.enchants()) {
			// Ultimate: pink bold. Max level: gold. Others: blue (like Hypixel's own colours)
			String color = e.ultimate() ? "§d§l" : e.max() ? "§6" : "§9";
			parts.add(color + e.shortName() + " " + e.level());
		}
		return parts;
	}

	/** Joins parts after a label, starting a new line whenever {@link #WRAP} pixels are used up. */
	private static void wrap(Font font, String label, List<String> parts, String sep, List<Component> out) {
		StringBuilder line = new StringBuilder(label);
		boolean first = true;
		for (String p : parts) {
			String next = first ? p : sep + p;
			if (!first && font.width(line + next) > WRAP) {
				out.add(Component.literal(line.toString()));
				line.setLength(0);
				line.append("  ").append(p);
			} else {
				line.append(next);
			}
			first = false;
		}
		out.add(Component.literal(line.toString()));
	}

	// ------------------------------------------------------------------ held item box

	@Override
	public void onTick(Minecraft mc) {
		if (++tickCounter < 4) {
			return;
		}
		tickCounter = 0;
		if (!heldBox.get() || mc.player == null || (skyblockOnly.get() && !SkyblockContext.onSkyblock())) {
			hud.clear();
			lastHeld = null;
			return;
		}
		hud.backgroundAlpha = (int) Math.round(opacity.get() * 2.55);
		hud.accent = accent.get();
		ItemStack held = mc.player.getMainHandItem();
		int s = stamp();
		if (held == lastHeld && s == lastHeldStamp) {
			return; // same stack object as before: nothing changed
		}
		lastHeld = held;
		lastHeldStamp = s;
		Info info = held.isEmpty() ? NONE : info(held);
		if (info == NONE) {
			hud.clear();
			return;
		}
		int n = buildBox(info, mc.font);
		hud.setLines(box, n, mc.font);
	}

	private int buildBox(Info info, Font font) {
		List<Component> lines = new ArrayList<>(8);
		if (!info.stats().isEmpty()) {
			List<String> parts = new ArrayList<>();
			for (ItemInfo.Stat st : info.stats()) {
				parts.add("§" + st.color() + st.label() + " " + st.value());
			}
			wrap(font, "", parts, "  ", lines);
		}
		if (!info.enchants().isEmpty()) {
			wrap(font, "", enchantParts(info), " §8· ", lines);
		}
		if (showMissing.get() && !info.type().isEmpty()) {
			if (info.missing().isEmpty()) {
				lines.add(Component.literal("§a✔ All optimal enchants"));
			} else {
				List<String> parts = new ArrayList<>();
				for (String m : info.missing()) {
					parts.add("§7" + m);
				}
				wrap(font, "§cMissing: ", parts, "§8, ", lines);
			}
		}
		int n = 0;
		box[n++] = info.name();
		for (Component c : lines) {
			if (n >= MAX_BOX_LINES) {
				break;
			}
			box[n++] = c.getString().strip();
		}
		return n;
	}

	// ------------------------------------------------------------------ smoke test

	/** The tooltip lines this module adds for a stack, as plain text (smoke test). */
	public List<String> tooltipTextFor(ItemStack stack) {
		List<Component> lines = new ArrayList<>();
		onTooltip(stack, lines);
		List<String> out = new ArrayList<>(lines.size());
		for (Component c : lines) {
			out.add(c.getString().replaceAll("§.", ""));
		}
		return out;
	}

	public void setShowMissing(boolean value) {
		showMissing.set(value);
	}

	public void setSkyblockOnly(boolean value) {
		skyblockOnly.set(value);
	}

	/** Lines in the held item box right now (smoke test), or empty. */
	public boolean boxShown() {
		return hud.hasContent();
	}
}

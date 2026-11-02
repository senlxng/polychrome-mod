package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.dungeon.PartyFinder;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * Party Finder helper: in the Party Finder menu, a party's tooltip gets a line with the
 * classes nobody has picked yet ("Missing: Healer, Tank"). Worked out once per item.
 */
public final class PartyFinderModule extends Module implements TooltipListener,
		dev.senlxng.skyblockmod.module.listener.MessageListener, dev.senlxng.skyblockmod.module.listener.TickListener {
	private static final java.util.regex.Pattern JOINED = java.util.regex.Pattern.compile(
			"^Party Finder > (\\w{1,16}) joined the dungeon group! \\((\\w+) Level (\\d+)\\)");
	private final BooleanSetting missingClasses = add(new BooleanSetting(
			"missing_classes", "Missing classes", "Show which classes a party still needs", true));
	private final BooleanSetting stats = add(new BooleanSetting(
			"stats", "Player stats", "Catacombs level and secrets of members and joiners (needs /polychrome apikey)", true));
	private final BooleanSetting gear = add(new BooleanSetting(
			"gear", "Player gear", "Members' weapon and armour (needs /polychrome apikey; hidden if their inventory API is off)", true));
	private String apiKey = "";
	/** People who just joined: shown in chat once their stats arrive. */
	private final java.util.Map<String, Long> waiting = new java.util.LinkedHashMap<>();

	private ItemStack lastStack;
	private Component lastLine;
	private final List<String> lore = new ArrayList<>();

	public PartyFinderModule() {
		super("party_finder", "Party Finder", "Missing classes, and members' Catacombs level, secrets and gear", Category.DUNGEONS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		lastStack = null;
		lastLine = null;
	}

	@Override
	public void onTooltip(ItemStack stack, List<Component> lines) {
		if (!missingClasses.get()) {
			return;
		}
		var screen = Minecraft.getInstance().gui.screen();
		if (screen == null || !screen.getTitle().getString().contains("Party Finder")) {
			return;
		}
		if (stack != lastStack) {
			lastStack = stack;
			lastLine = build(stack);
		}
		if (lastLine != null) {
			lines.add(lastLine);
		}
		if (stats.get() && dev.senlxng.skyblockmod.dungeon.ProfileService.hasKey()) {
			for (var m : dev.senlxng.skyblockmod.dungeon.PartyFinder.members(lore)) {
				var st = dev.senlxng.skyblockmod.dungeon.ProfileService.get(m.name());
				lines.add(Component.literal(m.name() + ": " + statsText(st)).withStyle(ChatFormatting.GRAY));
				String g = gear.get() ? gearText(st) : "";
				if (!g.isEmpty()) {
					lines.add(Component.literal("  " + g).withStyle(ChatFormatting.DARK_GRAY));
				}
			}
		}
	}

	/** "Cata 42.3 · 31.2k secrets", or "looking up...". */
	public static String statsText(dev.senlxng.skyblockmod.dungeon.PlayerStats st) {
		if (st == null) {
			return "looking up...";
		}
		return (Double.isNaN(st.cataLevel) ? "Cata ?" : "Cata " + String.format(java.util.Locale.ROOT, "%.1f", st.cataLevel))
				+ " · " + (st.secrets < 0 ? "? secrets" : TextUtil.formatCompact(st.secrets) + " secrets");
	}

	/** "Hyperion · Necron's armor", "gear hidden (API off)", or "" while unknown. */
	public static String gearText(dev.senlxng.skyblockmod.dungeon.PlayerStats st) {
		if (st == null || st.gear == null) {
			return "";
		}
		if (st.gear.hidden) {
			return "gear hidden (inventory API off)";
		}
		String w = st.gear.weapon.isEmpty() ? "no weapon found" : st.gear.weapon;
		return st.gear.armor.isEmpty() ? w : w + " · " + st.gear.armor;
	}

	public void setApiKey(String key) {
		apiKey = key == null ? "" : key.trim();
		dev.senlxng.skyblockmod.dungeon.ProfileService.setKey(apiKey);
		dev.senlxng.skyblockmod.config.ConfigManager.markDirty();
	}

	@Override
	public void saveData(com.google.gson.JsonObject out) {
		out.addProperty("api_key", apiKey);
	}

	@Override
	public void loadData(com.google.gson.JsonObject in) {
		apiKey = in.has("api_key") ? in.get("api_key").getAsString() : "";
		dev.senlxng.skyblockmod.dungeon.ProfileService.setKey(apiKey);
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar || !stats.get()) {
			return;
		}
		java.util.regex.Matcher m = JOINED.matcher(TextUtil.clean(message.getString()));
		if (m.find() && dev.senlxng.skyblockmod.dungeon.ProfileService.hasKey()) {
			dev.senlxng.skyblockmod.dungeon.ProfileService.get(m.group(1));
			waiting.put(m.group(1), System.currentTimeMillis());
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		if (waiting.isEmpty()) {
			return;
		}
		var it = waiting.entrySet().iterator();
		while (it.hasNext()) {
			var e = it.next();
			var st = dev.senlxng.skyblockmod.dungeon.ProfileService.get(e.getKey());
			if (st != null) {
				String g = gear.get() ? gearText(st) : "";
				dev.senlxng.skyblockmod.ui.Alerts.chat(e.getKey() + ": " + statsText(st) + (g.isEmpty() ? "" : " · " + g),
						ChatFormatting.AQUA);
				it.remove();
			} else if (System.currentTimeMillis() - e.getValue() > 20_000) {
				it.remove(); // lookup failed or too slow: stay quiet
			}
		}
	}

	private Component build(ItemStack stack) {
		ItemLore l = stack.get(DataComponents.LORE);
		if (l == null) {
			return null;
		}
		lore.clear();
		for (Component c : l.lines()) {
			lore.add(TextUtil.clean(c.getString()));
		}
		String text = PartyFinder.missingLine(lore);
		return text.isEmpty() ? null : Component.literal(text).withStyle(ChatFormatting.YELLOW);
	}
}

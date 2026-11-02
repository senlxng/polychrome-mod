package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.garden.Crop;
import dev.senlxng.skyblockmod.garden.Fortune;
import dev.senlxng.skyblockmod.garden.GardenState;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Farming Fortune breakdown for what you hold and wear (read from the tooltips' "Farming
 * Fortune: +X" lines), the total from the tab list's Stats widget, and the cheapest next
 * enchant upgrade for the held tool (bazaar price per fortune).
 */
public final class FarmingFortuneModule extends Module implements TickListener {
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
			EquipmentSlot.FEET};

	private final BooleanSetting upgrade = add(new BooleanSetting(
			"upgrade", "Cheapest upgrade", "Show the cheapest enchant upgrade for the held tool", true));

	private final TextBoxElement hud = addHud(new TextBoxElement("fortune", "Farming Fortune", 0.5f, 0.8f,
			"Farming Fortune ☘1,234", "Tool 312 (+25 Wheat) · Armor 240", "Other 682",
			"Next: Turbo-Wheat 3 → 4  +5 for 1.2M"));
	private final String[] lines = new String[5];
	private final List<String> lore = new ArrayList<>();
	private final Map<String, Integer> enchants = new HashMap<>();
	private int ticks;

	public FarmingFortuneModule() {
		super("farming_fortune", "Farming Fortune", "Where your farming fortune comes from and the cheapest upgrade",
				Category.GARDEN);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 20 != 0) {
			return;
		}
		GardenState.tick();
		if (mc.player == null || (!GardenState.inGarden() && !testMode)) {
			hud.clear();
			return;
		}
		ItemStack tool = mc.player.getMainHandItem();
		String toolId = readEnchants(tool);
		Crop crop = Crop.ofTool(toolId);
		double[] t = fortune(tool, crop);
		if (crop == null && t[0] <= 0) {
			hud.clear(); // only while holding a farming tool
			return;
		}
		double armor = 0;
		for (EquipmentSlot s : ARMOR) {
			armor += fortune(mc.player.getItemBySlot(s), crop)[0];
		}
		double total = GardenState.tab().farmingFortune;
		int n = 0;
		lines[n++] = "Farming Fortune " + (Double.isNaN(total) ? "(turn on the Stats tab widget)" : "☘" + TextUtil.formatNumber(total));
		lines[n++] = "Tool " + TextUtil.formatNumber(t[0])
				+ (t[1] > 0 && crop != null ? " (+" + TextUtil.formatNumber(t[1]) + " " + crop.displayName + ")" : "")
				+ " · Armor " + TextUtil.formatNumber(armor);
		if (!Double.isNaN(total)) {
			lines[n++] = "Other (pet, upgrades, skill...) " + TextUtil.formatNumber(Math.max(0, total - t[0] - armor));
		}
		if (upgrade.get() && crop != null) {
			List<Fortune.Upgrade> ups = Fortune.upgrades(enchants, crop, ItemValue::book);
			lines[n++] = ups.isEmpty() ? "Next: no enchant upgrade priced"
					: "Next: " + ups.get(0).name() + "  +" + TextUtil.formatNumber(ups.get(0).fortune()) + " for "
							+ TextUtil.formatCompact(ups.get(0).cost());
		}
		hud.setLines(lines, n, mc.font);
	}

	/** Fills {@link #enchants} from the item's data; returns its SkyBlock id ("" if none). */
	private String readEnchants(ItemStack stack) {
		enchants.clear();
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null || data.isEmpty()) {
			return "";
		}
		CompoundTag tag = data.copyTag();
		CompoundTag e = tag.getCompoundOrEmpty("enchantments");
		for (String k : e.keySet()) {
			enchants.put(k, e.getIntOr(k, 0));
		}
		return tag.getStringOr("id", "");
	}

	private double[] fortune(ItemStack stack, Crop crop) {
		if (stack.isEmpty()) {
			return new double[2];
		}
		ItemLore l = stack.get(DataComponents.LORE);
		if (l == null) {
			return new double[2];
		}
		lore.clear();
		for (Component c : l.lines()) {
			lore.add(TextUtil.clean(c.getString()));
		}
		return Fortune.ofItem(lore, crop);
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
	}

	/** Box lines (smoke test). */
	public TextBoxElement hudForTest() {
		return hud;
	}
}

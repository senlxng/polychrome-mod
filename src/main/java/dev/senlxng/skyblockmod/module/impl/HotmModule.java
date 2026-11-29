package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.mining.HotmTree;
import dev.senlxng.skyblockmod.mining.MiningState;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ScreenListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.SideBox;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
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
 * HOTM Powder: open your Heart of the Mountain and a box next to it shows how much Mithril,
 * Gemstone and Glacite powder you've put into your perks, how much is left to max every perk,
 * and how much you have. Hovering a perk adds its own "Spent / To max" line. Levels are read from
 * the menu (scroll it to the top too, so every perk is seen) and remembered for
 * {@code /polychrome hotm}.
 */
public final class HotmModule extends Module implements TickListener, ScreenListener, TooltipListener {
	private final HotmTree tree = new HotmTree();
	private final TextBoxElement box = new TextBoxElement("hotm", "HOTM Powder", 0f, 0f, "HOTM Powder");
	private final List<String> lore = new ArrayList<>();
	private final String[] lines = new String[8];
	private AbstractContainerScreen<?> open;
	private int ticks;

	public HotmModule() {
		super("hotm", "HOTM Powder", "In your Heart of the Mountain: powder spent on perks and left to max them",
				Category.MINING);
		box.backgroundAlpha = 230;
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
	public void saveData(JsonObject out) {
		JsonArray perks = new JsonArray();
		for (HotmTree.Seen s : tree.perks().values()) {
			JsonObject o = new JsonObject();
			o.addProperty("name", s.name);
			o.addProperty("level", s.level);
			o.addProperty("max", s.max);
			o.addProperty("powder", s.powder == null ? "" : s.powder.name());
			o.addProperty("cost", s.shownCost);
			perks.add(o);
		}
		out.add("perks", perks);
		JsonArray reset = new JsonArray();
		for (long v : tree.resetSpent) {
			reset.add(v);
		}
		out.add("reset", reset);
		out.addProperty("tier", tree.tier);
	}

	@Override
	public void loadData(JsonObject in) {
		tree.clear();
		if (in.has("perks") && in.get("perks").isJsonArray()) {
			for (JsonElement e : in.getAsJsonArray("perks")) {
				if (!e.isJsonObject()) {
					continue;
				}
				JsonObject o = e.getAsJsonObject();
				String name = o.has("name") ? o.get("name").getAsString() : "";
				int level = o.has("level") ? o.get("level").getAsInt() : 0;
				int max = o.has("max") ? o.get("max").getAsInt() : level;
				String powder = o.has("powder") ? o.get("powder").getAsString() : "";
				long cost = o.has("cost") ? o.get("cost").getAsLong() : -1;
				List<String> fake = new ArrayList<>();
				fake.add("Level " + level + "/" + max);
				if (cost >= 0 && !powder.isEmpty()) {
					fake.add("Cost");
					fake.add(TextUtil.formatNumber(cost) + " " + powder.charAt(0) + powder.substring(1).toLowerCase(java.util.Locale.ROOT) + " Powder");
				}
				tree.read(name, fake);
			}
		}
		if (in.has("tier")) {
			tree.tier = in.get("tier").getAsInt();
		}
		if (in.has("reset") && in.get("reset").isJsonArray() && in.getAsJsonArray("reset").size() == 3) {
			for (int i = 0; i < 3; i++) {
				tree.resetSpent[i] = in.getAsJsonArray("reset").get(i).getAsLong();
			}
		}
	}

	private static boolean isHotm(Screen s) {
		return s instanceof AbstractContainerScreen<?> && s.getTitle().getString().contains("Heart of the Mountain");
	}

	@Override
	public void onScreenInit(Minecraft mc, Screen screen, int width, int height) {
		if (isHotm(screen)) {
			AbstractContainerScreen<?> cs = (AbstractContainerScreen<?>) screen;
			open = cs;
			ticks = 9;
			ScreenEvents.afterExtract(screen).register((s, g, mx, my, pt) -> SideBox.draw(g, mc.font, cs, box));
		}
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
		if (++ticks % 10 != 0) {
			return;
		}
		boolean learned = false;
		for (Slot slot : open.getMenu().slots) {
			if (slot.container instanceof Inventory) {
				continue;
			}
			ItemStack st = slot.getItem();
			ItemLore l = st.isEmpty() ? null : st.get(DataComponents.LORE);
			if (l == null) {
				continue;
			}
			lore.clear();
			for (Component c : l.lines()) {
				lore.add(TextUtil.clean(c.getString()));
			}
			learned |= tree.read(TextUtil.clean(st.getHoverName().getString()), lore);
		}
		if (learned) { // the config save is debounced
			ConfigManager.markDirty();
		}
		int n = summary(lines);
		box.setLines(lines, n, mc.font);
	}

	/** The box lines (also /polychrome hotm). */
	private int summary(String[] out) {
		HotmTree.Totals t = tree.totals();
		double[] have = MiningState.tab().powder;
		int n = 0;
		out[n++] = "HOTM Powder (" + t.perks + " perks read)";
		for (HotmTree.Powder p : HotmTree.Powder.values()) {
			int i = p.ordinal();
			if (t.spent[i] == 0 && t.toMax[i] == 0) {
				continue;
			}
			String line = p.label() + ": spent " + TextUtil.formatCompact(t.spent[i]) + " · to max " + TextUtil.formatCompact(t.toMax[i]);
			if (!Double.isNaN(have[i])) {
				line += " · have " + TextUtil.formatCompact(have[i]);
			}
			out[n++] = line;
		}
		if (t.perks == 0) {
			out[n++] = "Scroll through the menu to read your perks";
		}
		if (t.unknown > 0) {
			out[n++] = "+ " + t.unknown + " perk" + (t.unknown == 1 ? "" : "s") + " without a known cost";
		}
		out[n++] = t.exactSpent ? "Spent: from the Reset item (exact)" : "Spent: added up from your levels";
		return n;
	}

	public List<String> report() {
		String[] out = new String[8];
		int n = summary(out);
		List<String> l = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			l.add(out[i]);
		}
		if (tree.perks().isEmpty()) {
			l.add("Open your Heart of the Mountain (/hotm) once so the perks can be read.");
		}
		return l;
	}

	@Override
	public void onTooltip(ItemStack stack, List<Component> tooltip) {
		if (open == null || tooltip.isEmpty()) {
			return;
		}
		long[] p = tree.perk(TextUtil.clean(stack.getHoverName().getString()));
		if (p == null) {
			return;
		}
		String powder = HotmTree.Powder.values()[(int) p[2]].label();
		tooltip.add(Component.literal("Spent: " + TextUtil.formatCompact(p[0]) + " · To max: " + TextUtil.formatCompact(p[1])
				+ " " + powder + " Powder").withStyle(ChatFormatting.AQUA));
	}

	public HotmTree treeForTest() {
		return tree;
	}

	public TextBoxElement boxForTest() {
		return box;
	}
}

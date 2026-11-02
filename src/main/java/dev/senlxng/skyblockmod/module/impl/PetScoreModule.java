package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.TooltipListener;
import dev.senlxng.skyblockmod.pets.PetLevels;
import dev.senlxng.skyblockmod.pets.PetScore;
import dev.senlxng.skyblockmod.pets.PetState;
import dev.senlxng.skyblockmod.pets.PetText;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pet helper: on any pet's tooltip, its held item (and what it's worth), XP left to max
 * level, and how much it would add to your pet score. Your score is learned from your Pets
 * menu (open it once per page). Also remembers which pet you have out and its held item.
 */
public final class PetScoreModule extends Module implements TickListener, TooltipListener {
	private static final Pattern LVL = Pattern.compile("\\[Lvl (\\d+)]\\s*(.+)");

	private final PetScore score = new PetScore();
	private ItemStack lastStack;
	private int lastScore = -1;
	private final List<Component> cached = new ArrayList<>();
	private int ticks;

	public PetScoreModule() {
		super("pet_score", "Pet Helper", "Pet item, XP to max and pet score gain on pet tooltips", Category.SKILLS);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		lastStack = null;
	}

	@Override
	public void saveData(JsonObject out) {
		out.add("score", score.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		score.fromJson(in.get("score"));
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 10 != 0 || !(mc.gui.screen() instanceof AbstractContainerScreen<?> cs)) {
			return;
		}
		if (TextUtil.clean(cs.getTitle().getString()).startsWith("Pets")) {
			readMenu(cs);
		}
	}

	/** Records every pet in the open Pets menu (also the smoke test's way in). */
	public void readMenu(AbstractContainerScreen<?> cs) {
		int before = score.total();
		for (Slot s : cs.getMenu().slots) {
			if (s.container instanceof Inventory || !s.hasItem()) {
				continue;
			}
			Pet p = pet(s.getItem());
			if (p == null) {
				continue;
			}
			int r = PetLevels.rarityIndex(p.info.tier);
			score.add(p.info.type, r, p.level >= PetLevels.maxLevel(p.name));
			if (p.info.active || p.lore.contains("Click to despawn!")) {
				PetState.setActive(p.name, p.info.type, r, heldName(p.info.heldItem));
			}
		}
		if (score.total() != before) {
			dev.senlxng.skyblockmod.config.ConfigManager.markDirty();
		}
	}

	private record Pet(PetText.Info info, String name, int level, String lore) {
	}

	private static Pet pet(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null || data.isEmpty()) {
			return null;
		}
		CompoundTag tag = data.copyTag();
		if (!tag.getStringOr("id", "").equals("PET")) {
			return null;
		}
		PetText.Info info = PetText.info(tag.getStringOr("petInfo", ""));
		if (info == null) {
			return null;
		}
		String name = TextUtil.clean(stack.getHoverName().getString());
		int level = 1;
		Matcher m = LVL.matcher(name);
		if (m.find()) {
			level = Integer.parseInt(m.group(1));
			name = m.group(2).trim();
		}
		StringBuilder lore = new StringBuilder();
		ItemLore l = stack.get(DataComponents.LORE);
		if (l != null) {
			for (Component c : l.lines()) {
				lore.append(TextUtil.clean(c.getString())).append('\n');
			}
		}
		return new Pet(info, name, level, lore.toString());
	}

	private static String heldName(String id) {
		if (id == null || id.isEmpty()) {
			return "";
		}
		var item = dev.senlxng.skyblockmod.itemlist.ItemRepository.db().byId(id);
		return item != null ? TextUtil.clean(item.name) : PetText.pretty(id);
	}

	@Override
	public void onTooltip(ItemStack stack, List<Component> lines) {
		if (stack != lastStack || score.total() != lastScore) {
			lastStack = stack;
			lastScore = score.total();
			build(stack, cached);
		}
		lines.addAll(cached);
	}

	private void build(ItemStack stack, List<Component> out) {
		out.clear();
		Pet p = pet(stack);
		if (p == null) {
			return;
		}
		int r = PetLevels.rarityIndex(p.info.tier);
		int max = PetLevels.maxLevel(p.name);
		if (p.info.heldItem != null && !p.info.heldItem.isEmpty()) {
			double worth = ItemValue.sellById(p.info.heldItem);
			out.add(Component.literal("Held item: " + heldName(p.info.heldItem)
					+ (Double.isNaN(worth) ? "" : " (" + TextUtil.formatCompact(worth) + ")")).withStyle(ChatFormatting.GRAY));
		}
		if (!Double.isNaN(p.info.exp) && r >= 0 && p.level < max) {
			double toMax = PetLevels.toReach(1, 0, r, max, max) - p.info.exp;
			if (toMax > 0) {
				out.add(Component.literal("XP to level " + max + ": " + TextUtil.formatCompact(toMax)).withStyle(ChatFormatting.GRAY));
			}
		}
		if (r >= 0) {
			boolean atMax = p.level >= max;
			int gain = score.gain(p.info.type, r, atMax);
			String text;
			if (score.pets() == 0) {
				text = "Pet score: worth " + PetScore.of(r, atMax) + " (open /pets to compare)";
			} else if (gain > 0) {
				text = "Pet score: +" + gain + " if you add it (you have " + score.total() + ")";
			} else {
				text = "Pet score: no gain (you have this pet at least this good)";
			}
			out.add(Component.literal(text).withStyle(gain > 0 ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
		}
	}

	/** Chat summary for /polychrome pets. */
	public String summary() {
		if (score.pets() == 0) {
			return "No pets seen yet: open /pets (every page) once.";
		}
		int s = score.total();
		int next = PetScore.nextMilestone(s);
		return "Pet score " + s + " from " + score.pets() + " pets · Magic Find +" + PetScore.magicFind(s)
				+ (next > 0 ? " · next +1 at " + next : " · all milestones done");
	}

	public PetScore scoreForTest() {
		return score;
	}

	/** Tooltip lines for a stack (smoke test). */
	public List<String> linesFor(ItemStack stack) {
		List<Component> out = new ArrayList<>();
		build(stack, out);
		List<String> s = new ArrayList<>();
		for (Component c : out) {
			s.add(c.getString());
		}
		return s;
	}
}

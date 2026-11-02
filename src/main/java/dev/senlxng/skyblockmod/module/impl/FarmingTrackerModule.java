package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.garden.Crop;
import dev.senlxng.skyblockmod.garden.CropCounter;
import dev.senlxng.skyblockmod.garden.GardenState;
import dev.senlxng.skyblockmod.garden.MenuProgress;
import dev.senlxng.skyblockmod.hud.BarBoxElement;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.module.setting.KeySetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.skyblock.XpRate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Garden farming numbers in one box: crops and coins per hour (paused when you stop), the
 * crop milestone and Garden level with bars and time left, plus a small speed / yaw / pitch box.
 *
 * <p>Crops are counted from the held tool's own counter (Hypixel item data "mined_crops" or
 * "farmed_cultivating", so tools with a Counter or Cultivating). Milestone and Garden level
 * are read when you open the Crop Milestones menu or the Garden level item, then counted on.
 */
public final class FarmingTrackerModule extends Module implements TickListener, MessageListener {
	private static final int READ_TICKS = 4;
	private static final int REFRESH_TICKS = 10;

	private final NumberSetting idle = add(new NumberSetting(
			"idle", "Pause after", "Stop the clock when no crops come in for this long", 20, 5, 300, 5, " s"));
	private final NumberSetting window = add(new NumberSetting(
			"window", "Rate window", "How much recent farming the per-hour numbers are based on", 5, 1, 30, 1, " min"));
	private final ChoiceSetting priceMode = add(new ChoiceSetting(
			"price", "Coin value", "What one crop is worth for coins/hour", 0, "Best of NPC / Bazaar", "NPC", "Bazaar"));
	private final BooleanSetting milestone = add(new BooleanSetting(
			"milestone", "Crop milestone", "Bar and time to the next crop milestone (open Crop Milestones once)", true));
	private final BooleanSetting gardenLevel = add(new BooleanSetting(
			"garden_level", "Garden level", "Bar and time to the next Garden level (hover the Garden level item once)", true));
	private final BooleanSetting angles = add(new BooleanSetting(
			"angles", "Speed & angles box", "A small box with your speed, yaw and pitch", true));
	private final NumberSetting decimals = add(new NumberSetting(
			"decimals", "Angle decimals", "Digits after the point for yaw and pitch", 1, 0, 3, 1, ""));
	private final BooleanSetting gardenOnly = add(new BooleanSetting(
			"garden_only", "Only in the Garden", "Hide the boxes outside the Garden", true));
	private final KeySetting resetKey = add(new KeySetting(
			"reset_key", "Reset key", "Key that starts a new farming session", KeySetting.NONE));

	private final BarBoxElement box = addHud(new BarBoxElement("farming", "Farming", 0f, 0.7f,
			"Farming · Wheat", "Crops 1.2M/h · +45.3k", "Coins 7.2M/h · +271k", "Milestone 24: 45%   2h 10m",
			"Garden Level 13: 30%   4h 00m"));
	private final TextBoxElement anglesBox = addHud(new TextBoxElement("angles", "Speed & Angles", 0.5f, 0.56f,
			"9.8 b/s · Yaw 90.0° · Pitch 2.9°"));

	private final CropCounter counter = new CropCounter();
	private ItemStack lastHeld;
	private boolean toolKnowsCrop;
	private long lastAngleKey = Long.MIN_VALUE;
	private final XpRate crops = new XpRate();
	private final XpRate coins = new XpRate();
	private Crop crop;
	private int ticks;
	private boolean keyWasDown;

	// Milestones: what the menu showed, minus crops counted since (per crop)
	private final double[] milestoneLeft = new double[Crop.VALUES.length];
	private final double[] milestoneNeeded = new double[Crop.VALUES.length];
	private final int[] milestoneNext = new int[Crop.VALUES.length];
	// Garden level from its menu item
	private int gardenNext = -1;
	private double gardenLeft = Double.NaN;
	private double gardenNeeded = Double.NaN;
	private double seenGardenXp;

	// Speed (blocks per second over the last half second)
	private final double[] lastX = new double[10];
	private final double[] lastZ = new double[10];
	private int speedIdx;
	private final String[] angleBuf = new String[1];
	private final List<String> loreBuf = new ArrayList<>();

	public FarmingTrackerModule() {
		super("farming_tracker", "Farming Tracker",
				"Crops and coins per hour, crop milestone and Garden level bars, speed and angles", Category.GARDEN);
		java.util.Arrays.fill(milestoneLeft, Double.NaN);
		java.util.Arrays.fill(milestoneNeeded, Double.NaN);
		java.util.Arrays.fill(milestoneNext, -1);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		box.clear();
		anglesBox.clear();
		counter.reset();
	}

	public void resetSession() {
		crops.reset();
		coins.reset();
		counter.reset();
	}

	private static long now() {
		return System.nanoTime() / 1_000_000;
	}

	// ------------------------------------------------------------------ saved milestone data

	@Override
	public void saveData(JsonObject out) {
		JsonObject m = new JsonObject();
		for (Crop c : Crop.VALUES) {
			int i = c.ordinal();
			if (milestoneNext[i] > 0 && !Double.isNaN(milestoneLeft[i])) {
				JsonObject e = new JsonObject();
				e.addProperty("next", milestoneNext[i]);
				e.addProperty("left", milestoneLeft[i]);
				e.addProperty("needed", milestoneNeeded[i]);
				m.add(c.name(), e);
			}
		}
		out.add("milestones", m);
		if (gardenNext > 0) {
			JsonObject g = new JsonObject();
			g.addProperty("next", gardenNext);
			g.addProperty("left", gardenLeft);
			g.addProperty("needed", gardenNeeded);
			out.add("garden_level", g);
		}
	}

	@Override
	public void loadData(JsonObject in) {
		if (in.has("milestones") && in.get("milestones").isJsonObject()) {
			JsonObject m = in.getAsJsonObject("milestones");
			for (Crop c : Crop.VALUES) {
				if (m.has(c.name())) {
					JsonObject e = m.getAsJsonObject(c.name());
					milestoneNext[c.ordinal()] = e.get("next").getAsInt();
					milestoneLeft[c.ordinal()] = e.get("left").getAsDouble();
					milestoneNeeded[c.ordinal()] = e.has("needed") ? e.get("needed").getAsDouble() : Double.NaN;
				}
			}
		}
		if (in.has("garden_level") && in.get("garden_level").isJsonObject()) {
			JsonObject g = in.getAsJsonObject("garden_level");
			gardenNext = g.get("next").getAsInt();
			gardenLeft = g.get("left").getAsDouble();
			gardenNeeded = g.has("needed") ? g.get("needed").getAsDouble() : Double.NaN;
		}
	}

	// ------------------------------------------------------------------ input

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (!actionBar && SkyblockContext.onSkyblock()) {
			String line = TextUtil.clean(message.getString());
			GardenState.onChat(message, line, now());
		}
	}

	@Override
	public void onTick(Minecraft mc) {
		GardenState.tick();
		double xpTotal = GardenState.gardenXpTotal();
		if (xpTotal > seenGardenXp) {
			if (gardenLeft >= 0) {
				gardenLeft = Math.max(0, gardenLeft - (xpTotal - seenGardenXp));
			}
			seenGardenXp = xpTotal;
		}
		boolean down = resetKey.isBound() && mc.gui.screen() == null
				&& InputConstants.isKeyDown(mc.getWindow(), resetKey.get());
		if (down && !keyWasDown) {
			resetSession();
		}
		keyWasDown = down;
		if (mc.player == null) {
			return;
		}
		trackSpeed(mc);
		ticks++;
		if (ticks % READ_TICKS == 0) {
			readTool(mc);
		}
		if (ticks % REFRESH_TICKS == 0) {
			readMenu(mc);
			rebuild(mc);
		}
	}

	/** Reads the held tool's counter and counts new crops. */
	private void readTool(Minecraft mc) {
		ItemStack held = mc.player.getMainHandItem();
		Crop looking = cropAt(mc);
		if (held == lastHeld) {
			// Hypixel sends a new item when the counter changes: same object, nothing new
			if (looking != null && !toolKnowsCrop) {
				crop = looking;
			}
			return;
		}
		lastHeld = held;
		toolKnowsCrop = false;
		CustomData data = held.get(DataComponents.CUSTOM_DATA);
		if (data == null || data.isEmpty()) {
			counter.reset();
			if (looking != null) {
				crop = looking;
			}
			return;
		}
		CompoundTag tag = data.copyTag();
		String id = tag.getStringOr("id", "");
		long value = tag.getLongOr("mined_crops", -1L);
		if (value < 0) {
			value = tag.getLongOr("farmed_cultivating", -1L);
		}
		Crop toolCrop = Crop.ofTool(id);
		if (toolCrop != null) {
			crop = toolCrop;
			toolKnowsCrop = true;
		} else if (looking != null) {
			crop = looking;
		}
		long gain = counter.update(id + tag.getStringOr("uuid", ""), value);
		if (gain > 0) {
			addCrops(gain);
		}
	}

	/** Counts crops (also used by the smoke test). */
	public void addCrops(long gain) {
		long t = now();
		long idleMs = Math.round(idle.get() * 1000);
		crops.add(t, gain, idleMs);
		coins.add(t, gain * unitPrice(crop), idleMs);
		if (crop != null) {
			int i = crop.ordinal();
			if (!Double.isNaN(milestoneLeft[i])) {
				milestoneLeft[i] = Math.max(0, milestoneLeft[i] - gain);
			}
		}
	}

	private double unitPrice(Crop c) {
		if (c == null) {
			return 0;
		}
		double bz = ItemValue.sellById(c.itemId);
		return switch (priceMode.index()) {
			case 1 -> c.npcPrice;
			case 2 -> Double.isNaN(bz) ? c.npcPrice : bz;
			default -> Double.isNaN(bz) ? c.npcPrice : Math.max(bz, c.npcPrice);
		};
	}

	/** The crop block you're looking at, or null. */
	private static Crop cropAt(Minecraft mc) {
		HitResult hit = mc.hitResult;
		if (!(hit instanceof BlockHitResult bh) || hit.getType() != HitResult.Type.BLOCK || mc.level == null) {
			return null;
		}
		Block b = mc.level.getBlockState(bh.getBlockPos()).getBlock();
		if (b == Blocks.WHEAT) {
			return Crop.WHEAT;
		} else if (b == Blocks.CARROTS) {
			return Crop.CARROT;
		} else if (b == Blocks.POTATOES) {
			return Crop.POTATO;
		} else if (b == Blocks.PUMPKIN) {
			return Crop.PUMPKIN;
		} else if (b == Blocks.MELON) {
			return Crop.MELON;
		} else if (b == Blocks.RED_MUSHROOM || b == Blocks.BROWN_MUSHROOM) {
			return Crop.MUSHROOM;
		} else if (b == Blocks.COCOA) {
			return Crop.COCOA;
		} else if (b == Blocks.CACTUS) {
			return Crop.CACTUS;
		} else if (b == Blocks.SUGAR_CANE) {
			return Crop.SUGAR_CANE;
		} else if (b == Blocks.NETHER_WART) {
			return Crop.NETHER_WART;
		}
		return null;
	}

	/** Reads milestone / Garden level progress from an open menu. */
	private void readMenu(Minecraft mc) {
		if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> screen)) {
			return;
		}
		String title = TextUtil.clean(screen.getTitle().getString());
		boolean milestones = title.contains("Crop Milestones");
		for (Slot slot : screen.getMenu().slots) {
			if (slot.container instanceof Inventory || slot.getItem().isEmpty()) {
				continue;
			}
			ItemStack stack = slot.getItem();
			String name = TextUtil.clean(stack.getHoverName().getString());
			boolean garden = name.startsWith("Garden Level");
			Crop c = milestones ? Crop.find(name) : null;
			if (c == null && !garden) {
				continue;
			}
			MenuProgress p = progress(stack);
			if (p == null) {
				continue;
			}
			if (garden) {
				readGardenLevel(p);
			} else {
				milestoneNext[c.ordinal()] = p.nextLevel;
				milestoneNeeded[c.ordinal()] = p.needed;
				milestoneLeft[c.ordinal()] = !Double.isNaN(p.remaining()) ? p.remaining() : Double.NaN;
				ConfigManager.markDirty();
			}
		}
	}

	/** Progress from a menu item's lore (also used by the smoke test). */
	public void readGardenLevel(MenuProgress p) {
		gardenNext = p.nextLevel;
		gardenNeeded = p.needed;
		gardenLeft = p.remaining();
		ConfigManager.markDirty();
	}

	/** Smoke test: what the Crop Milestones menu would show. */
	public void setMilestoneForTest(Crop c, int next, double left, double needed) {
		milestoneNext[c.ordinal()] = next;
		milestoneLeft[c.ordinal()] = left;
		milestoneNeeded[c.ordinal()] = needed;
	}

	private MenuProgress progress(ItemStack stack) {
		ItemLore lore = stack.get(DataComponents.LORE);
		if (lore == null) {
			return null;
		}
		loreBuf.clear();
		for (Component l : lore.lines()) {
			loreBuf.add(TextUtil.clean(l.getString()));
		}
		return MenuProgress.parse(loreBuf);
	}

	// ------------------------------------------------------------------ boxes

	private boolean shown() {
		return !gardenOnly.get() || GardenState.inGarden();
	}

	/** Sets the crop being farmed (smoke test). */
	public void setCropForTest(Crop c) {
		crop = c;
	}

	private void rebuild(Minecraft mc) {
		if (!shown() || (crop == null && crops.sessionXp() == 0)) {
			box.clear();
			return;
		}
		long t = now();
		long win = Math.round(window.get() * 60_000);
		boolean paused = crops.idle(t, Math.round(idle.get() * 1000));
		double cph = crops.perHour(win);
		double coinsPh = coins.perHour(win);
		box.begin();
		box.line("Farming" + (crop != null ? " · " + crop.displayName : ""), paused ? "Paused" : null);
		box.line("Crops " + (Double.isNaN(cph) ? "..." : TextUtil.formatCompact(cph) + "/h")
				+ " · +" + TextUtil.formatCompact(crops.sessionXp()), null);
		box.line("Coins " + (Double.isNaN(coinsPh) ? "..." : TextUtil.formatCompact(coinsPh) + "/h")
				+ " · +" + TextUtil.formatCompact(coins.sessionXp()), null);
		if (milestone.get() && crop != null) {
			int i = crop.ordinal();
			if (milestoneNext[i] > 0 && !Double.isNaN(milestoneLeft[i])) {
				double needed = milestoneNeeded[i];
				double f = needed > 0 ? 1 - milestoneLeft[i] / needed : Double.NaN;
				String eta = cph > 0 && !paused ? TextUtil.formatDuration(milestoneLeft[i] / cph * 3600) : TextUtil.formatCompact(milestoneLeft[i]) + " left";
				box.bar("Milestone " + milestoneNext[i] + (Double.isNaN(f) ? "" : ": " + Math.round(f * 100) + "%"), eta, f);
			} else {
				box.line("Milestone: open Crop Milestones once", null);
			}
		}
		if (gardenLevel.get() && gardenNext > 0 && !Double.isNaN(gardenLeft)) {
			double f = gardenNeeded > 0 ? 1 - gardenLeft / gardenNeeded : Double.NaN;
			double gph = GardenState.gardenXpPerHour();
			String eta = gph > 0 ? TextUtil.formatDuration(gardenLeft / gph * 3600) : TextUtil.formatCompact(gardenLeft) + " XP left";
			box.bar("Garden Level " + gardenNext + (Double.isNaN(f) ? "" : ": " + Math.round(f * 100) + "%"), eta, f);
		}
		box.end(mc.font);
	}

	private void trackSpeed(Minecraft mc) {
		int i = speedIdx % lastX.length;
		double oldX = lastX[i];
		double oldZ = lastZ[i];
		lastX[i] = mc.player.getX();
		lastZ[i] = mc.player.getZ();
		boolean full = speedIdx >= lastX.length;
		speedIdx++;
		if (!angles.get() || !shown()) {
			anglesBox.clear();
			return;
		}
		if (speedIdx % 2 != 0) {
			return; // 10 times a second is plenty
		}
		double speed = full ? Math.hypot(lastX[i] - oldX, lastZ[i] - oldZ) * 20.0 / lastX.length : 0;
		float yaw = Mth.wrapDegrees(mc.player.getYRot());
		float pitch = mc.player.getXRot();
		int d = (int) Math.round(decimals.get());
		double scale = Math.pow(10, d);
		long key = Math.round(speed * 10) * 31_000_000L + Math.round(yaw * scale) * 7919 + Math.round(pitch * scale) + d;
		if (key == lastAngleKey && anglesBox.hasContent()) {
			return; // nothing moved: keep the text
		}
		lastAngleKey = key;
		String fmt = "%." + d + "f";
		angleBuf[0] = String.format(java.util.Locale.ROOT, "%.1f b/s · Yaw " + fmt + "° · Pitch " + fmt + "°", speed, yaw, pitch);
		anglesBox.setLines(angleBuf, 1, mc.font);
	}

	/** Box lines (smoke test). */
	public BarBoxElement boxForTest() {
		return box;
	}

	public TextBoxElement anglesForTest() {
		return anglesBox;
	}

	public void setGardenOnlyForTest(boolean v) {
		gardenOnly.set(v);
	}
}

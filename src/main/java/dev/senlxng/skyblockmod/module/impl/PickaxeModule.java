package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.mining.Drill;
import dev.senlxng.skyblockmod.mining.MiningState;
import dev.senlxng.skyblockmod.mining.PickaxeAbility;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ChatFilterListener;
import dev.senlxng.skyblockmod.module.listener.HudListener;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import dev.senlxng.skyblockmod.ui.CrosshairBar;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * Pickaxe ability cooldown (Mining Speed Boost, Pickobulus...) and, while you hold a drill,
 * its fuel and parts with a low-fuel warning. The cooldown is learned from Hypixel's own
 * "used" and "now available" messages, so Heart of the Mountain upgrades are counted.
 */
public final class PickaxeModule extends Module implements TickListener, MessageListener, ChatFilterListener, HudListener {
	private final BooleanSetting readyAlert = add(new BooleanSetting(
			"ready_alert", "Ready title", "Show a title when the ability is ready again", false));
	private final NumberSetting lowFuel = add(new NumberSetting(
			"low_fuel", "Low fuel warning", "Warn when drill fuel drops below this", 10, 0, 50, 5, "%"));
	private final BooleanSetting hideCooldownMsg = add(new BooleanSetting(
			"hide_cooldown_msg", "Hide \"on cooldown\" messages", "Hide \"This ability is on cooldown for Xs\" when you click too early", true));
	private final BooleanSetting soonWarning = add(new BooleanSetting(
			"soon_warning", "Ready-soon warning", "A small grey note and a soft tick a few seconds before the ability is ready", true));
	private final NumberSetting soonSeconds = add(new NumberSetting(
			"soon_seconds", "Warn this early", "How many seconds before it's ready", 3, 1, 10, 1, "s"));
	private final BooleanSetting crosshairBar = add(new BooleanSetting(
			"crosshair_bar", "Crosshair bar", "A thin, faint bar right of the crosshair that fills up while the ability is on cooldown and flashes green when it's ready", true));
	private final BooleanSetting everywhere = add(new BooleanSetting(
			"everywhere", "Show everywhere", "Show the box on any island, not only mining islands", false));

	private final TextBoxElement hud = addHud(new TextBoxElement("pickaxe", "Pickaxe", 1f, 0.97f,
			"Mining Speed Boost · 38s", "Fuel 2,345 / 3,000 (78%)", "Titanium Tank · Ruby Engine"));
	private final PickaxeAbility ability = new PickaxeAbility();
	private final String[] lines = new String[3];
	private final List<String> lore = new ArrayList<>();
	private ItemStack lastHeld;
	private boolean miningTool;
	private boolean pickobulusTool;
	private boolean soonShown = true;
	private Drill drill;
	private boolean fuelWarned;
	private int ticks;
	private boolean barShown;
	private boolean cooling;
	private long readyAt = -1;
	/** Frames the crosshair bar was drawn (smoke test). */
	public int barFramesForTest;

	public PickaxeModule() {
		super("pickaxe", "Pickaxe & Drill", "Pickaxe ability cooldown, drill fuel and parts", Category.MINING);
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
	public void saveData(JsonObject out) {
		JsonObject c = new JsonObject();
		ability.learned().forEach(c::addProperty);
		out.add("cooldowns", c);
	}

	@Override
	public void loadData(JsonObject in) {
		if (in.has("cooldowns") && in.get("cooldowns").isJsonObject()) {
			JsonObject c = in.getAsJsonObject("cooldowns");
			for (String k : c.keySet()) {
				ability.setCooldown(k, c.get(k).getAsLong());
			}
		}
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar || !SkyblockContext.onSkyblock()) {
			return;
		}
		String line = TextUtil.clean(message.getString());
		double cd = PickaxeAbility.cooldownSeconds(line);
		if (cd >= 0 && (PickaxeAbility.isPickaxeCooldownLine(line) || miningTool)) {
			ability.syncRemaining(Math.round(cd * 1000), now()); // Hypixel's own number: exact
			return;
		}
		boolean wasReady = ability.remaining(now()) == 0;
		if (ability.onChat(line, now())) {
			ConfigManager.markDirty();
			if (!wasReady && ability.remaining(now()) == 0 && readyAlert.get()) {
				Alerts.alert(ability.ability() + " is ready!", ChatFormatting.GREEN, true, true);
			}
		}
	}

	@Override
	public boolean hideMessage(Component message, boolean actionBar) {
		return !actionBar && hideCooldownMsg.get() && SkyblockContext.onSkyblock()
				&& PickaxeAbility.cooldownSeconds(TextUtil.clean(message.getString())) >= 0;
	}

	/** The pickaxe ability clock (for Pickobulus Preview). */
	public PickaxeAbility ability() {
		return ability;
	}

	/** Holding a pickaxe or drill whose ability is Pickobulus (lore), or the last ability used was Pickobulus. */
	public boolean holdingPickobulus() {
		return pickobulusTool || (miningTool && "Pickobulus".equals(ability.ability()));
	}

	private static long now() {
		return System.nanoTime() / 1_000_000;
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 5 != 0 || mc.player == null) {
			return;
		}
		ItemStack held = mc.player.getMainHandItem();
		if (held != lastHeld) {
			lastHeld = held;
			drill = readDrill(held); // also fills lore
			miningTool = !lore.isEmpty() && dev.senlxng.skyblockmod.mining.Pickobulus.isMiningTool(lore);
			pickobulusTool = miningTool && dev.senlxng.skyblockmod.mining.Pickobulus.inLore(lore);
			if (drill != null) {
				double f = drill.fraction();
				if (f * 100 < lowFuel.get() && !fuelWarned) {
					fuelWarned = true;
					Alerts.alert("Drill fuel low: " + Math.round(f * 100) + "%", ChatFormatting.YELLOW, true, true);
				} else if (f * 100 >= lowFuel.get() + 5) {
					fuelWarned = false;
				}
			}
		}
		long soon = ability.remaining(now());
		if (soon > 0 && soon <= soonSeconds.get() * 1000) {
			if (!soonShown && soonWarning.get() && SkyblockContext.onSkyblock()) {
				soonShown = true;
				soonNote(mc, ability.ability() + " ready in " + Math.max(1, Math.round(soon / 1000.0)) + "s");
			}
		} else if (soon > soonSeconds.get() * 1000) {
			soonShown = false; // armed again for the next cooldown
		}
		boolean show = SkyblockContext.onSkyblock() && (everywhere.get() || MiningState.onMiningIsland() || testMode);
		barShown = show && crosshairBar.get() && miningTool;
		long left = ability.remaining(now());
		if (!show || (left < 0 && drill == null)) {
			hud.clear();
			return;
		}
		int n = 0;
		if (left >= 0) {
			lines[n++] = ability.ability() + " · " + (left == 0 ? "ready" : TextUtil.formatDuration(left / 1000.0));
		}
		if (drill != null) {
			lines[n++] = "Fuel " + TextUtil.formatNumber(drill.fuel) + " / " + TextUtil.formatNumber(drill.maxFuel)
					+ " (" + Math.round(drill.fraction() * 100) + "%)";
			String parts = String.join(" · ", List.of(drill.tank, drill.engine, drill.module).stream()
					.filter(s -> !s.isEmpty() && !s.equals("Not Installed")).toList());
			if (!parts.isEmpty()) {
				lines[n++] = parts;
			}
		}
		hud.accent = left == 0 ? 0xFF50FF78 : dev.senlxng.skyblockmod.ui.Theme.ACCENT;
		hud.setLines(lines, n, mc.font);
	}

	@Override
	public void onHud(GuiGraphicsExtractor g, DeltaTracker delta) {
		long now = now();
		long left = ability.remaining(now);
		if (left > 0) {
			cooling = true;
		} else if (cooling && left == 0) {
			cooling = false;
			readyAt = now;
		}
		Minecraft mc = Minecraft.getInstance();
		if (!barShown || left < 0 || CrosshairBar.hidden(mc)) {
			return;
		}
		long readyMs = left > 0 ? -1 : (readyAt < 0 ? CrosshairBar.READY_SHOW_MS : now - readyAt);
		if (readyMs >= CrosshairBar.READY_SHOW_MS) {
			return;
		}
		float progress = 1f - (float) left / Math.max(1, ability.cooldownMs(ability.ability()));
		CrosshairBar.draw(g, true, progress, readyMs, 0x80FFFFFF);
		barFramesForTest++;
	}

	/** Subtle: a small grey subtitle for a second and a quiet tick, no chat line. */
	private static void soonNote(Minecraft mc, String text) {
		soonLast = text;
		mc.gui.hud.setTimes(2, 18, 6);
		mc.gui.hud.setTitle(Component.literal(""));
		mc.gui.hud.setSubtitle(Component.literal(text).withStyle(ChatFormatting.GRAY));
		if (mc.player != null) {
			mc.player.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HAT.value(), 0.35f, 1.6f);
		}
	}

	/** Last ready-soon note (smoke test). */
	public static String soonLast = "";

	private Drill readDrill(ItemStack stack) {
		lore.clear();
		ItemLore l = stack.get(DataComponents.LORE);
		if (l == null) {
			return null;
		}
		for (Component c : l.lines()) {
			lore.add(TextUtil.clean(c.getString()));
		}
		return Drill.parse(lore);
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
	}

	/** Box (smoke test). */
	public TextBoxElement hudForTest() {
		return hud;
	}
}

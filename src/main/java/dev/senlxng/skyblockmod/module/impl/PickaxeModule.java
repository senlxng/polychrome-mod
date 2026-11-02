package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.mining.Drill;
import dev.senlxng.skyblockmod.mining.MiningState;
import dev.senlxng.skyblockmod.mining.PickaxeAbility;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import net.minecraft.ChatFormatting;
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
public final class PickaxeModule extends Module implements TickListener, MessageListener {
	private final BooleanSetting readyAlert = add(new BooleanSetting(
			"ready_alert", "Ready title", "Show a title when the ability is ready again", false));
	private final NumberSetting lowFuel = add(new NumberSetting(
			"low_fuel", "Low fuel warning", "Warn when drill fuel drops below this", 10, 0, 50, 5, "%"));
	private final BooleanSetting everywhere = add(new BooleanSetting(
			"everywhere", "Show everywhere", "Show the box on any island, not only mining islands", false));

	private final TextBoxElement hud = addHud(new TextBoxElement("pickaxe", "Pickaxe", 1f, 0.97f,
			"Mining Speed Boost · 38s", "Fuel 2,345 / 3,000 (78%)", "Titanium Tank · Ruby Engine"));
	private final PickaxeAbility ability = new PickaxeAbility();
	private final String[] lines = new String[3];
	private final List<String> lore = new ArrayList<>();
	private ItemStack lastHeld;
	private Drill drill;
	private boolean fuelWarned;
	private int ticks;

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
		boolean wasReady = ability.remaining(now()) == 0;
		if (ability.onChat(line, now())) {
			ConfigManager.markDirty();
			if (!wasReady && ability.remaining(now()) == 0 && readyAlert.get()) {
				Alerts.alert(ability.ability() + " is ready!", ChatFormatting.GREEN, true, true);
			}
		}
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
			drill = readDrill(held);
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
		boolean show = SkyblockContext.onSkyblock() && (everywhere.get() || MiningState.onMiningIsland() || testMode);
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

	private Drill readDrill(ItemStack stack) {
		ItemLore l = stack.get(DataComponents.LORE);
		if (l == null) {
			return null;
		}
		lore.clear();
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

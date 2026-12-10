package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.hud.BarBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.qol.Cooldowns;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * One box for every item ability on cooldown: when you right- or left-click with an item
 * whose description has an ability and a cooldown, a bar counts down until it's ready.
 * Hypixel's "on cooldown for 3s" message corrects it; "not enough mana" cancels it.
 */
public final class CooldownsModule extends Module implements TickListener, MessageListener {
	private final BarBoxElement hud = addHud(new BarBoxElement("cooldowns", "Cooldowns", 0.62f, 0.8f,
			"Cooldowns", "Wither Impact  3.2s", "Ragnarok  24s"));
	private final Cooldowns cooldowns = new Cooldowns();
	private final List<String> lore = new ArrayList<>();
	private ItemStack lastHeld;
	private Cooldowns.Ability heldAbility;
	private boolean useWasDown;
	private boolean attackWasDown;
	private String lastUsed;
	private int ticks;

	public CooldownsModule() {
		super("cooldowns", "Cooldowns", "Every item ability on cooldown in one box, with bars", Category.UTILITIES);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		cooldowns.clear();
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.player == null || (!SkyblockContext.onSkyblock() && !testMode)) {
			hud.clear();
			return;
		}
		ItemStack held = mc.player.getMainHandItem();
		if (held != lastHeld) {
			lastHeld = held;
			heldAbility = read(held);
		}
		boolean use = mc.options.keyUse.isDown();
		boolean attack = mc.options.keyAttack.isDown();
		if (mc.gui.screen() == null && heldAbility != null) {
			boolean fired = heldAbility.rightClick() ? use && !useWasDown : attack && !attackWasDown;
			if (fired) {
				used(heldAbility, System.currentTimeMillis());
			}
		}
		useWasDown = use;
		attackWasDown = attack;
		if (++ticks % 2 == 0) {
			show(mc);
		}
	}

	/** You used this ability (also the smoke test's way in). */
	public void used(Cooldowns.Ability a, long now) {
		if (cooldowns.used(a.name(), a.seconds(), now)) {
			lastUsed = a.name();
		}
	}

	private Cooldowns.Ability read(ItemStack st) {
		ItemLore l = st.isEmpty() ? null : st.get(DataComponents.LORE);
		if (l == null) {
			return null;
		}
		lore.clear();
		for (Component c : l.lines()) {
			lore.add(TextUtil.clean(c.getString()));
		}
		// Pickaxe / drill abilities belong to the Pickaxe box, which reads Hypixel's real "used" and "now available"
		// lines (0.5.22: this box guessed them from the description and showed a different time).
		if (dev.senlxng.skyblockmod.mining.Pickobulus.isMiningTool(lore)) {
			return null;
		}
		return Cooldowns.ability(lore);
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar || lastUsed == null) {
			return;
		}
		String s = message.getString();
		double left = Cooldowns.onCooldown(s);
		if (!Double.isNaN(left)) {
			cooldowns.sync(lastUsed, left, System.currentTimeMillis());
		} else if (s.contains("You do not have enough mana")) {
			cooldowns.cancel(lastUsed);
		}
	}

	private void show(Minecraft mc) {
		long now = System.currentTimeMillis();
		List<Cooldowns.Entry> list = cooldowns.active(now);
		if (list.isEmpty()) {
			hud.clear();
			return;
		}
		hud.begin();
		hud.line("Cooldowns", null);
		for (int i = 0; i < list.size() && i < 8; i++) {
			Cooldowns.Entry e = list.get(i);
			double left = e.left(now);
			hud.bar(e.name, left >= 10 ? Math.round(left) + "s" : String.format(Locale.ROOT, "%.1fs", left),
					e.total <= 0 ? 1 : 1 - left / e.total);
		}
		hud.end(mc.font);
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
		if (!v) {
			cooldowns.clear();
			hud.clear();
		}
	}

	public BarBoxElement hudForTest() {
		return hud;
	}
}

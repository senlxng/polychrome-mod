package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.combat.Bestiary;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.garden.MenuProgress;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * Bestiary: kills left to the next milestone for the mobs you're fighting. Open the Bestiary
 * menu once (the mob pages) so Polychrome knows where you stand; after that kills near you
 * are counted down (a mob's name tag vanishing next to you counts as a kill, so it's a close
 * estimate that's corrected every time you open the menu).
 */
public final class BestiaryModule extends Module implements TickListener {
	private static final double NEAR_SQ = 6 * 6;
	private static final long SHOW_MS = 5 * 60_000;

	private final TextBoxElement hud = addHud(new TextBoxElement("bestiary", "Bestiary", 1f, 0.42f,
			"Bestiary", "Zombie: 23 kills to tier V"));
	private final Bestiary bestiary = new Bestiary();
	/** Name stands near you that belong to a tracked mob: entity id -> that mob. */
	private final Int2ObjectOpenHashMap<Bestiary.Progress> near = new Int2ObjectOpenHashMap<>();
	private final List<String> lore = new ArrayList<>();
	private final String[] lines = new String[6];
	private int ticks;

	public BestiaryModule() {
		super("bestiary", "Bestiary", "Kills left to the next bestiary milestone for mobs you're fighting",
				Category.COMBAT);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
		near.clear();
	}

	public Bestiary bestiary() {
		return bestiary;
	}

	@Override
	public void saveData(JsonObject out) {
		out.add("mobs", bestiary.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		bestiary.fromJson(in.has("mobs") && in.get("mobs").isJsonObject() ? in.getAsJsonObject("mobs") : null);
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 5 != 0 || mc.level == null || mc.player == null) {
			return;
		}
		if (ticks % 20 == 0) {
			readMenu(mc);
		}
		if (!SkyblockContext.onSkyblock() && !testMode) {
			hud.clear();
			return;
		}
		long now = System.currentTimeMillis();
		// Tracked stands that are gone now: killed
		var it = near.int2ObjectEntrySet().iterator();
		while (it.hasNext()) {
			var e = it.next();
			Entity ent = mc.level.getEntity(e.getIntKey());
			if (ent == null || ent.isRemoved()) {
				bestiary.kill(e.getValue(), now);
				it.remove();
			} else if (ent.distanceToSqr(mc.player) > NEAR_SQ * 4) {
				it.remove(); // walked away from it
			}
		}
		// New stands close to you
		if (ticks % 10 == 0) {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof ArmorStand && e.hasCustomName() && !near.containsKey(e.getId())
						&& e.distanceToSqr(mc.player) < NEAR_SQ) {
					String name = TextUtil.clean(e.getCustomName().getString());
					if (name.indexOf('❤') > 0) { // a mob's name + health tag
						Bestiary.Progress p = bestiary.match(name);
						if (p != null) {
							near.put(e.getId(), p);
						}
					}
				}
			}
		}
		if (ticks % 20 != 0) {
			return;
		}
		int n = 0;
		lines[n++] = "Bestiary";
		for (Bestiary.Progress p : bestiary.all()) {
			if (n < lines.length && now - p.lastKill < SHOW_MS) {
				lines[n++] = p.name + ": " + (p.left <= 0 ? "tier " + p.nextTier + " reached!"
						: TextUtil.formatNumber(p.left) + " kills to tier " + p.nextTier);
			}
		}
		if (n == 1) {
			hud.clear();
		} else {
			hud.setLines(lines, n, mc.font);
		}
	}

	private void readMenu(Minecraft mc) {
		if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> screen)
				|| !TextUtil.clean(screen.getTitle().getString()).contains("Bestiary")) {
			return;
		}
		boolean changed = false;
		for (Slot slot : screen.getMenu().slots) {
			if (slot.container instanceof Inventory || slot.getItem().isEmpty()) {
				continue;
			}
			ItemLore l = slot.getItem().get(DataComponents.LORE);
			if (l == null) {
				continue;
			}
			lore.clear();
			for (Component c : l.lines()) {
				lore.add(TextUtil.clean(c.getString()));
			}
			MenuProgress p = MenuProgress.parse(lore);
			if (p != null && !Double.isNaN(p.remaining())) {
				bestiary.set(Bestiary.mobName(TextUtil.clean(slot.getItem().getHoverName().getString())), p.nextLevel, p.remaining());
				changed = true;
			}
		}
		if (changed) {
			ConfigManager.markDirty();
		}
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

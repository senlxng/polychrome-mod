package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.fishing.FishingStats;
import dev.senlxng.skyblockmod.fishing.TrophyFish;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.FishingRodItem;

/**
 * Trophy fish checklist (Crimson Isle): which fish and tiers you've caught (from the catch
 * messages, kept across sessions), how rare each is and what it needs. While you fish there,
 * a box shows your progress and the next missing fish with its condition. A new fish or tier
 * gets a chat line. {@code /polychrome trophy} lists all of them.
 */
public final class TrophyFishModule extends Module implements MessageListener, TickListener {
	private final TextBoxElement hud = addHud(new TextBoxElement("trophy", "Trophy Fish", 1f, 0.42f,
			"Trophy fish: 34 / 72", "Next: Gusher (Common)", "7-16 seconds after a volcano eruption"));
	private final String[] lines = new String[3];
	private int ticks;

	public TrophyFishModule() {
		super("trophy_fish", "Trophy Fish", "Trophy fish checklist with rarity and how to catch each", Category.FISHING);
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
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar || (!SkyblockContext.onSkyblock() && !testMode)) {
			return;
		}
		TrophyFish.Catch c = TrophyFish.fromChat(TextUtil.clean(message.getString()));
		if (c == null) {
			return;
		}
		boolean first = FishingStats.SHARED.trophies(c.fish(), c.tier()) == 0;
		FishingStats.SHARED.trophy(c);
		ConfigManager.markDirty();
		if (first) {
			Alerts.chat("New trophy: " + c.fish().label + " " + TrophyFish.TIERS[c.tier()] + " ("
					+ FishingStats.SHARED.trophyTiersDone() + " / 72)", ChatFormatting.GOLD);
		}
	}

	/** The commonest fish you have no bronze of yet, else the commonest missing silver, etc. */
	public static TrophyFish nextMissing() {
		for (int tier = 0; tier < TrophyFish.TIERS.length; tier++) {
			for (TrophyFish f : TrophyFish.VALUES) {
				if (FishingStats.SHARED.trophies(f, tier) == 0) {
					return f;
				}
			}
		}
		return null;
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 20 != 0 || mc.player == null) {
			return;
		}
		boolean show = (SkyblockContext.island() == Island.CRIMSON_ISLE || testMode)
				&& mc.player.getMainHandItem().getItem() instanceof FishingRodItem;
		if (!show) {
			hud.clear();
			return;
		}
		lines[0] = "Trophy fish: " + FishingStats.SHARED.trophyTiersDone() + " / 72";
		TrophyFish next = nextMissing();
		int n = 1;
		if (next != null) {
			lines[n++] = "Next: " + next.label + " (" + next.rarity + ")";
			lines[n++] = next.condition;
		}
		hud.setLines(lines, n, mc.font);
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

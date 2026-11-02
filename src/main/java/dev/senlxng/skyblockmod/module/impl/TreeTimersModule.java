package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.foraging.ChopWatcher;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import dev.senlxng.skyblockmod.render.WorldShapes;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;

/**
 * Tree regrow timers: a small label over logs you chopped saying when they'll be back
 * ("12s", learned per island from what you've seen grow back) or how long ago you chopped
 * them while it's still learning. Labels are depth-tested (walls hide them).
 */
public final class TreeTimersModule extends Module implements TickListener, WorldRenderListener {
	private static final double RANGE_SQ = 24 * 24;

	private final FormattedCharSequence[] text = new FormattedCharSequence[ChopWatcher.MAX_SPOTS];
	private final long[] pos = new long[ChopWatcher.MAX_SPOTS];
	private int shown;
	private int ticks;

	public TreeTimersModule() {
		super("tree_timers", "Tree Timers", "When the trees you chopped grow back (learned as you play)", Category.FORAGING);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		shown = 0;
	}

	@Override
	public void saveData(JsonObject out) {
		out.add("regrow", ChopWatcher.REGROW.toJson());
	}

	@Override
	public void loadData(JsonObject in) {
		ChopWatcher.REGROW.fromJson(in.has("regrow") && in.get("regrow").isJsonObject() ? in.getAsJsonObject("regrow") : null);
	}

	@Override
	public void onTick(Minecraft mc) {
		ChopWatcher.tick(mc);
		if (++ticks % 10 != 0 || mc.player == null) {
			return;
		}
		if (ticks % 600 == 0) {
			ConfigManager.markDirty(); // keep learned regrow times
		}
		if (!SkyblockContext.onSkyblock() && !testMode) {
			shown = 0;
			return;
		}
		long now = System.currentTimeMillis();
		long expect = ChopWatcher.REGROW.expected(SkyblockContext.islandName());
		Vec3 me = mc.player.position();
		int n = 0;
		for (int i = 0; i < ChopWatcher.spots && n < text.length; i++) {
			long p = ChopWatcher.SPOT_POS[i];
			if (me.distanceToSqr(BlockPos.getX(p) + 0.5, BlockPos.getY(p), BlockPos.getZ(p) + 0.5) > RANGE_SQ) {
				continue;
			}
			long age = now - ChopWatcher.SPOT_AT[i];
			String label = expect > 0 ? (expect > age ? TextUtil.formatDuration((expect - age) / 1000.0) : "any moment")
					: TextUtil.formatDuration(age / 1000.0) + " ago";
			pos[n] = p;
			text[n] = Component.literal(label).getVisualOrderText();
			n++;
		}
		shown = n;
	}

	@Override
	public void onWorldRender(LevelRenderContext ctx) {
		if (shown == 0) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		PoseStack ps = ctx.poseStack();
		var cam = ctx.levelState().cameraRenderState;
		Vec3 cp = cam.pos;
		for (int i = 0; i < shown; i++) {
			long p = pos[i];
			WorldShapes.label(ps, ctx.submitNodeCollector(), cam, mc.font, text[i], BlockPos.getX(p) + 0.5 - cp.x,
					BlockPos.getY(p) + 0.6 - cp.y, BlockPos.getZ(p) + 0.5 - cp.z, 0xFFB4FF8C, false, 0.8f);
		}
	}

	public int shownForTest() {
		return shown;
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
	}
}

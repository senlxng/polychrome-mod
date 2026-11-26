package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.senlxng.skyblockmod.bossbar.BossTag;
import dev.senlxng.skyblockmod.bossbar.SlayerBoss;
import dev.senlxng.skyblockmod.combat.HealthRing;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Slayer health ring: a clean gauge-style arc on the ground around your slayer boss, filled
 * by its health (green, yellow, red) with a dark track behind it and a gap at the back.
 * It stays flat on the ground under the boss, also when the boss is knocked into the air.
 * Health comes from the boss's name tag; the fullest health seen counts as 100%. Drawn
 * depth-tested: walls hide it, like they hide the boss.
 */
public final class SlayerRingModule extends Module implements TickListener, WorldRenderListener {
	private static final int SEGMENTS = 64;

	private static final int GROUND_SEARCH = 24;

	// New ids (0.5.3): the old ones kept the old, thinner sizes in saved settings
	private final NumberSetting size = add(new NumberSetting(
			"ring_size", "Size", "How far the ring sits from the boss", 1.2, 0.6, 3.0, 0.1, "x"));
	private final NumberSetting thickness = add(new NumberSetting(
			"ring_width", "Width", "How wide the ring is", 0.5, 0.1, 1.2, 0.05, " blocks"));

	private int tagId = -1;
	private Entity mob;
	private Entity tag;
	private double maxSeen;
	private double health = Double.NaN;
	private double shown = 1;
	private long lastFrame;
	private int ticks;
	/** Top of the ground under the boss: the ring stays here when the boss is knocked up. */
	private double groundY = Double.NaN;
	private final net.minecraft.core.BlockPos.MutableBlockPos probe = new net.minecraft.core.BlockPos.MutableBlockPos();

	// Filled in each frame for the geometry callback (no allocations)
	private float cx;
	private float cy;
	private float cz;
	private float radius;
	private float width;
	private double start;
	private double fill;
	private int fillColor;

	public SlayerRingModule() {
		super("slayer_ring", "Slayer Health Ring", "A 3D health ring on the ground around your slayer boss",
				Category.SLAYER);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		mob = null;
		tag = null;
		tagId = -1;
		groundY = Double.NaN;
	}

	@Override
	public void onTick(Minecraft mc) {
		if (mc.level == null) {
			return;
		}
		Entity m = mob;
		if (m != null && m.isAlive()) {
			groundY = groundBelow(mc, m);
		}
		if (++ticks % 5 != 0) {
			return;
		}
		if (SkyblockContext.slayerBoss().isEmpty() && !testMode) {
			mob = null;
			tagId = -1;
			return;
		}
		int id = SlayerBoss.current(mc);
		if (id != tagId) {
			tagId = id;
			maxSeen = 0;
			shown = 1;
			mob = null;
		}
		tag = id < 0 ? null : mc.level.getEntity(id);
		if (tag == null || !tag.hasCustomName()) {
			mob = null;
			return;
		}
		BossTag.Parsed p = BossTag.parse(tag.getCustomName().getString());
		if (p == null) {
			mob = null;
			return;
		}
		health = p.health();
		maxSeen = Math.max(maxSeen, health);
		if (mob == null || !mob.isAlive()) {
			mob = findMob(mc, tag);
		}
	}

	/** Top of the first solid block at or under the mob's feet (its own Y if none is near). */
	private double groundBelow(Minecraft mc, Entity m) {
		double y = m.getY();
		int bx = net.minecraft.util.Mth.floor(m.getX());
		int bz = net.minecraft.util.Mth.floor(m.getZ());
		int by = net.minecraft.util.Mth.floor(y);
		for (int i = 0; i < GROUND_SEARCH; i++) {
			probe.set(bx, by - i, bz);
			var shape = mc.level.getBlockState(probe).getCollisionShape(mc.level, probe);
			if (!shape.isEmpty()) {
				double top = probe.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
				if (top <= y + 0.01) {
					return top;
				}
			}
		}
		return y;
	}

	/** The boss itself: the nearest living non-stand entity under its name tag. */
	private static Entity findMob(Minecraft mc, Entity tag) {
		Entity best = null;
		double bestD = Double.MAX_VALUE;
		for (Entity e : mc.level.getEntities(tag, tag.getBoundingBox().inflate(1.5, 4, 1.5))) {
			if (!(e instanceof LivingEntity) || e instanceof ArmorStand || e instanceof Player || e.getY() > tag.getY()) {
				continue;
			}
			double dx = e.getX() - tag.getX();
			double dz = e.getZ() - tag.getZ();
			double d = dx * dx + dz * dz;
			if (d < bestD) {
				bestD = d;
				best = e;
			}
		}
		return best;
	}

	@Override
	public void onWorldRender(LevelRenderContext ctx) {
		Entity m = mob;
		if (m == null || !m.isAlive() || tag == null) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		Vec3 pos = m.getPosition(pt);
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		long now = System.nanoTime();
		double dt = lastFrame == 0 ? 0 : Math.min(0.1, (now - lastFrame) / 1e9);
		lastFrame = now;
		shown = dev.senlxng.skyblockmod.ui.Anim.reduced ? HealthRing.fraction(health, maxSeen)
				: HealthRing.ease(shown, HealthRing.fraction(health, maxSeen), dt);

		cx = (float) (pos.x - cam.x);
		double gy = Double.isNaN(groundY) || groundY > pos.y + 0.01 ? pos.y : groundY;
		cy = (float) (gy - cam.y) + 0.05f; // just above the ground, even when the boss is in the air
		cz = (float) (pos.z - cam.z);
		radius = (float) ((m.getBbWidth() * 0.5 + 0.55) * size.get());
		width = (float) thickness.get();
		start = HealthRing.start(cam.x, cam.z, pos.x, pos.z);
		fill = shown;
		fillColor = HealthRing.color(shown);
		PoseStack ps = ctx.poseStack();
		ps.pushPose();
		// Filled quads, depth-tested: walls hide the ring
		ctx.submitNodeCollector().submitCustomGeometry(ps, RenderTypes.debugQuads(), this::draw);
		ps.popPose();
	}

	/** Track (dark, full gauge) then the health fill on top, then a small bright cap at its end. */
	private void draw(PoseStack.Pose pose, VertexConsumer vc) {
		float inner = radius;
		float outer = radius + width;
		arc(pose, vc, 0, 1, inner - 0.03f, outer + 0.03f, cy, 0xA0101010);
		if (fill > 0.001) {
			arc(pose, vc, 0, fill, inner, outer, cy + 0.01f, fillColor & 0xE6FFFFFF);
			// A thin lighter edge on the outside makes it read as a clean bar
			arc(pose, vc, 0, fill, outer - 0.035f, outer, cy + 0.015f, 0xF0FFFFFF & (fillColor | 0x00404040));
		}
	}

	/** Part of the gauge from fraction {@code from} to {@code to}, as one quad per segment. */
	private void arc(PoseStack.Pose pose, VertexConsumer vc, double from, double to, float r0, float r1, float y, int argb) {
		int n = Math.max(1, (int) Math.ceil(SEGMENTS * (to - from)));
		for (int i = 0; i < n; i++) {
			double a0 = start + HealthRing.SWEEP * (from + (to - from) * i / n);
			double a1 = start + HealthRing.SWEEP * (from + (to - from) * (i + 1) / n);
			float c0 = (float) Math.cos(a0);
			float s0 = (float) Math.sin(a0);
			float c1 = (float) Math.cos(a1);
			float s1 = (float) Math.sin(a1);
			float x0i = cx + c0 * r0;
			float z0i = cz + s0 * r0;
			float x0o = cx + c0 * r1;
			float z0o = cz + s0 * r1;
			float x1i = cx + c1 * r0;
			float z1i = cz + s1 * r0;
			float x1o = cx + c1 * r1;
			float z1o = cz + s1 * r1;
			// Both windings so it shows from above and below whatever the culling
			vc.addVertex(pose, x0i, y, z0i).setColor(argb);
			vc.addVertex(pose, x0o, y, z0o).setColor(argb);
			vc.addVertex(pose, x1o, y, z1o).setColor(argb);
			vc.addVertex(pose, x1i, y, z1i).setColor(argb);
			vc.addVertex(pose, x1i, y, z1i).setColor(argb);
			vc.addVertex(pose, x1o, y, z1o).setColor(argb);
			vc.addVertex(pose, x0o, y, z0o).setColor(argb);
			vc.addVertex(pose, x0i, y, z0i).setColor(argb);
		}
	}

	private boolean testMode;

	public void setTestMode(boolean v) {
		testMode = v;
		if (!v) {
			mob = null;
			tagId = -1;
		}
	}

	/** The boss's feet height, NaN without one (smoke test). */
	public double mobYForTest() {
		return mob == null ? Double.NaN : mob.getY();
	}

	/** Height the ring is drawn at (smoke test). */
	public double groundForTest() {
		return groundY;
	}

	/** Health fraction the ring is aiming at, NaN without a boss (smoke test). */
	public double fractionForTest() {
		return mob == null ? Double.NaN : HealthRing.fraction(health, maxSeen);
	}
}

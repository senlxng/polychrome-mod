package dev.senlxng.skyblockmod.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.senlxng.skyblockmod.highlight.MobGlow;
import dev.senlxng.skyblockmod.highlight.NameTags;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.ModuleManager;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.listener.WorldRenderListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.npc.NpcNames;
import dev.senlxng.skyblockmod.party.Party;
import dev.senlxng.skyblockmod.party.PartyActivity;
import dev.senlxng.skyblockmod.render.WorldShapes;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Party Highlights (0.5.1-alpha): party members (from the Party Menu's party) and Diana mobs
 * stand out with a thin outline box and/or a flat single-colour tint.
 *
 * <p>By default everything is depth-tested: the box is drawn with normal lines and the tint is
 * the normal model pass, so walls hide them like the mob itself. The separate "Through walls"
 * setting (off by default, marked "Use at Own Risk — Hypixel Disallowed") turns on Minecraft's
 * own glowing outline for those entities, which shows through blocks. That is an explicit
 * exception the user asked for (see CLAUDE.md, hard rule 1).
 */
public final class PartyHighlightsModule extends Module implements TickListener, WorldRenderListener {
	private static final int SCAN_TICKS = 5;
	private static final int MAX = 48;
	private static final int OUTLINE = 0;
	private static final int UNICOLOR = 1;
	private static final int BOTH = 2;

	private final BooleanSetting members = add(new BooleanSetting("members", "Party members",
			"Highlight players in your party (needs the Party Menu module on to know the party)", true));
	private final ColorSetting memberColor = add(new ColorSetting("member_color", "Party colour",
			"Colour for party members", 0xFF5CE1FF));
	private final BooleanSetting dianaMobs = add(new BooleanSetting("diana", "Diana mobs",
			"Highlight Minos Inquisitors, Champions, Hunters, Gaia Constructs, Siamese Lynxes and Minotaurs", true));
	private final ColorSetting dianaColor = add(new ColorSetting("diana_color", "Diana mob colour",
			"Colour for Diana mobs", 0xFFFFAA00));
	private final ChoiceSetting style = add(new ChoiceSetting("style", "Style",
			"Outline = a thin box around them; Unicolor = the whole model in one flat colour", 0,
			"Outline", "Unicolor", "Both"));
	private final NumberSetting range = add(new NumberSetting("range", "Range", "Only this close", 48, 8, 96, 4, " blocks"));
	private final BooleanSetting throughWalls = add(new BooleanSetting("through_walls",
			"Through walls [Use at Own Risk — Hypixel Disallowed]",
			"Also show party members and Diana mobs through blocks (Minecraft's glow outline). Hypixel does not"
					+ " allow seeing players or mobs through walls: this can get your account banned. Off by default.",
			false));

	/** One highlighted entity's box: size + colour, drawn relative to its own feet. */
	private static final class Box implements SubmitNodeCollector.CustomGeometryRenderer {
		float w;
		float h;
		int color;

		@Override
		public void render(PoseStack.Pose pose, VertexConsumer vc) {
			float r = w / 2 + 0.05f;
			WorldShapes.box(pose, vc, color, 2f, -r, -0.02f, -r, r, h + 0.08f, r);
		}
	}

	private final Box[] boxes = new Box[MAX];
	private final Entity[] tracked = new Entity[MAX];
	private int trackedCount;
	private final List<Entity> stands = new ArrayList<>();
	private final List<LivingEntity> mobs = new ArrayList<>();
	private final Int2ObjectOpenHashMap<Integer> fill = new Int2ObjectOpenHashMap<>();
	private final Int2IntOpenHashMap outline = new Int2IntOpenHashMap();
	private Integer boxedMember;
	private Integer boxedDiana;
	private int ticks;
	private boolean anyIslandForTest;
	private int membersFound;
	private int dianaFound;
	private int boxesDrawn;

	public PartyHighlightsModule() {
		super("party_highlights", "Party Highlights",
				"Outline or tint party members and Diana mobs (depth-tested; through walls only if you allow it)",
				Category.PARTY);
		for (int i = 0; i < MAX; i++) {
			boxes[i] = new Box();
		}
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		fill.clear();
		outline.clear();
		MobGlow.setParty(fill, outline);
		trackedCount = 0;
		java.util.Arrays.fill(tracked, null);
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % SCAN_TICKS != 0) {
			return;
		}
		fill.clear();
		outline.clear();
		trackedCount = 0;
		membersFound = 0;
		dianaFound = 0;
		if (mc.level != null && mc.player != null && (SkyblockContext.onSkyblock() || anyIslandForTest)) {
			scan(mc);
		}
		for (int i = trackedCount; i < MAX; i++) {
			tracked[i] = null; // don't keep old entities alive
		}
		MobGlow.setParty(fill, outline);
	}

	private void scan(Minecraft mc) {
		int s = style.index();
		boolean tint = s == UNICOLOR || s == BOTH;
		boolean walls = throughWalls.get();
		int mc1 = memberColor.get() | 0xFF000000;
		int dc = dianaColor.get() | 0xFF000000;
		if (boxedMember == null || boxedMember != mc1) {
			boxedMember = mc1;
		}
		if (boxedDiana == null || boxedDiana != dc) {
			boxedDiana = dc;
		}
		Party party = members.get() && ModuleManager.byId("party") instanceof PartyModule pm && pm.isEnabled()
				? pm.party() : null;
		boolean anyMembers = party != null && party.size() > 0;
		stands.clear();
		mobs.clear();
		double maxSq = range.get() * range.get();
		Vec3 me = mc.player.position();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player || e.distanceToSqr(me) > maxSq) {
				continue;
			}
			if (e instanceof ArmorStand) {
				if (dianaMobs.get() && e.hasCustomName()) {
					stands.add(e);
				}
			} else if (e instanceof Player p && !NpcNames.isNpcUuid(p.getUUID())) {
				if (anyMembers && party.find(p.getName().getString()) != null) {
					mark(e, boxedMember, tint, walls);
					membersFound++;
				}
			} else if (e instanceof LivingEntity le && le.isAlive() && dianaMobs.get()) {
				mobs.add(le);
				if (le.hasCustomName() && PartyActivity.dianaTag(
						TextUtil.clean(le.getCustomName().getString()).toLowerCase(Locale.ROOT)) != null) {
					mark(le, boxedDiana, tint, walls);
					dianaFound++;
				}
			}
		}
		for (int i = 0; i < stands.size(); i++) {
			Entity stand = stands.get(i);
			if (PartyActivity.dianaTag(TextUtil.clean(stand.getCustomName().getString()).toLowerCase(Locale.ROOT)) == null) {
				continue;
			}
			LivingEntity mob = NameTags.mobUnder(stand, mobs);
			if (mob != null && !fill.containsKey(mob.getId()) && !isTracked(mob)) {
				mark(mob, boxedDiana, tint, walls);
				dianaFound++;
			}
		}
	}

	private boolean isTracked(Entity e) {
		for (int i = 0; i < trackedCount; i++) {
			if (tracked[i] == e) {
				return true;
			}
		}
		return false;
	}

	private void mark(Entity e, Integer color, boolean tint, boolean walls) {
		if (tint) {
			fill.put(e.getId(), color);
		}
		if (walls) {
			outline.put(e.getId(), color.intValue());
		}
		if (trackedCount < MAX) {
			tracked[trackedCount] = e;
			boxes[trackedCount].color = color;
			trackedCount++;
		}
	}

	@Override
	public void onWorldRender(LevelRenderContext ctx) {
		int s = style.index();
		if (trackedCount == 0 || (s != OUTLINE && s != BOTH)) {
			boxesDrawn = 0;
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		PoseStack ps = ctx.poseStack();
		SubmitNodeCollector out = ctx.submitNodeCollector();
		Vec3 cp = ctx.levelState().cameraRenderState.pos;
		int drawn = 0;
		for (int i = 0; i < trackedCount; i++) {
			Entity e = tracked[i];
			if (e == null || e.isRemoved()) {
				continue;
			}
			Box b = boxes[i];
			b.w = e.getBbWidth();
			b.h = e.getBbHeight();
			double x = e.xo + (e.getX() - e.xo) * pt;
			double y = e.yo + (e.getY() - e.yo) * pt;
			double z = e.zo + (e.getZ() - e.zo) * pt;
			ps.pushPose();
			ps.translate(x - cp.x, y - cp.y, z - cp.z);
			// Normal lines: depth-tested, walls hide the box (the through-walls mode uses the glow outline instead)
			out.submitCustomGeometry(ps, RenderTypes.lines(), b);
			ps.popPose();
			drawn++;
		}
		boxesDrawn = drawn;
	}

	// ------------------------------------------------------------------ smoke test

	public void setAnyIslandForTest(boolean v) {
		anyIslandForTest = v;
	}

	public int dianaFoundForTest() {
		return dianaFound;
	}

	public int membersFoundForTest() {
		return membersFound;
	}

	public int boxesDrawnForTest() {
		return boxesDrawn;
	}

	public void setForTest(int styleIndex, boolean walls) {
		style.setIndex(styleIndex);
		throughWalls.set(walls);
	}
}

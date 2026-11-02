package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.highlight.MobGlow;
import dev.senlxng.skyblockmod.highlight.MobRules;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.LocationListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.npc.NpcNames;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.visuals.ColorMath;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Makes chosen mobs glow in a colour: Ice Walkers (cyan, Dwarven Mines), rare mobs (gold),
 * slayer minibosses (red) and any names you add with {@code /polychrome highlight add}.
 *
 * <p>Hypixel puts a mob's name on a floating armor stand just above it. Every 10 ticks the
 * stands nearby are read; when a name matches, the mob right under that stand is put in
 * {@link MobGlow}'s table, which the glow layer draws. Same depth test as the mob itself:
 * walls hide the glow, like they hide the mob (no ESP).
 */
public final class MobHighlightModule extends Module implements TickListener, LocationListener {
	public static final int ICE_WALKER = 0;
	public static final int RARE = 1;
	public static final int MINIBOSS = 2;
	public static final int CUSTOM = 3;
	public static final int PEST = 4;
	private static final int GROUPS = 5;
	private static final int SCAN_TICKS = 10;
	private static final int MAX_CUSTOM = 50;

	/** Known rare mobs worth noticing (sea creatures, mining, Diana, Bayou). */
	static final String[] RARE_MOBS = {
			"Minos Inquisitor", "Lord Jawbus", "Thunder", "Great White Shark", "Yeti", "Reindrake",
			"The Sea Emperor", "Water Hydra", "Phantom Fisher", "Grim Reaper", "Golden Goblin", "Diamond Goblin",
			"Titanoboa", "Wiki Tiki", "Ragnarok", "Plhlegblast", "Abyssal Miner", "Fire Eel", "Lava Flame"};
	/** Slayer quest minibosses (all tiers). */
	static final String[] MINIBOSSES = {
			"Revenant Sycophant", "Revenant Champion", "Deformed Revenant", "Atoned Champion", "Atoned Revenant",
			"Tarantula Vermin", "Tarantula Beast", "Mutant Tarantula", "Pack Enforcer", "Sven Follower", "Sven Alpha",
			"Voidling Devotee", "Voidling Radical", "Voidcrazed Maniac", "Flare Demon", "Kindleheart Demon",
			"Burningsoul Demon"};

	private final BooleanSetting iceWalkers = add(new BooleanSetting(
			"ice_walkers", "Ice Walkers", "Highlight Ice Walkers in the Dwarven Mines", true));
	private final ColorSetting iceColor = add(new ColorSetting(
			"ice_color", "Ice Walker colour", "Glow colour for Ice Walkers", 0xFF00E5FF));
	private final BooleanSetting rare = add(new BooleanSetting(
			"rare", "Rare mobs", "Highlight rare mobs (Inquisitor, Jawbus, Thunder, Golden Goblin...)", true));
	private final ColorSetting rareColor = add(new ColorSetting(
			"rare_color", "Rare mob colour", "Glow colour for rare mobs", 0xFFFFC21A));
	private final BooleanSetting rareAlert = add(new BooleanSetting(
			"rare_alert", "Rare mob alert", "Say in chat when a rare mob shows up near you", true));
	private final BooleanSetting minibosses = add(new BooleanSetting(
			"minibosses", "Slayer minibosses", "Highlight slayer minibosses", true));
	private final ColorSetting minibossColor = add(new ColorSetting(
			"miniboss_color", "Miniboss colour", "Glow colour for slayer minibosses", 0xFFFF4040));
	private final BooleanSetting custom = add(new BooleanSetting(
			"custom", "My list", "Highlight the names added with /polychrome highlight add", true));
	private final ColorSetting customColor = add(new ColorSetting(
			"custom_color", "My list colour", "Glow colour for your own names", 0xFF7CFF5A));
	private final BooleanSetting pests = add(new BooleanSetting(
			"pests", "Garden pests", "Highlight pests in the Garden", true));
	private final ColorSetting pestColor = add(new ColorSetting(
			"pest_color", "Pest colour", "Glow colour for Garden pests", 0xFFB4FF3C));
	private final NumberSetting strength = add(new NumberSetting(
			"strength", "Glow strength", "How strongly highlighted mobs glow", 70, 10, 100, 5, "%"));
	private final NumberSetting range = add(new NumberSetting(
			"range", "Range", "Only look at mobs this close", 48, 16, 64, 8, " blocks"));

	private final MobRules rules = new MobRules();
	private final List<String> customNames = new ArrayList<>();
	private final boolean[] enabled = new boolean[GROUPS];
	private final Integer[] boxed = new Integer[GROUPS];
	private final List<Entity> stands = new ArrayList<>();
	private final List<LivingEntity> mobs = new ArrayList<>();
	private final IntOpenHashSet alerted = new IntOpenHashSet();
	private final int[] counts = new int[GROUPS];
	private int ticks;
	private boolean anyIslandForTest;

	public MobHighlightModule() {
		super("mob_highlight", "Mob Highlights",
				"Coloured glow on Ice Walkers, rare mobs, slayer minibosses, Garden pests and your own list (never through walls)",
				Category.VISUALS);
		rebuildRules();
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		MobGlow.clear();
		alerted.clear();
		java.util.Arrays.fill(counts, 0);
	}

	@Override
	public void onLocationChange(Island from, Island to) {
		MobGlow.clear();
		alerted.clear();
	}

	private void rebuildRules() {
		rules.removeGroup(ICE_WALKER);
		rules.removeGroup(RARE);
		rules.removeGroup(MINIBOSS);
		rules.removeGroup(CUSTOM);
		rules.removeGroup(PEST);
		rules.add("Ice Walker", ICE_WALKER);
		rules.add("ൠ", PEST); // every pest's name starts with the pest symbol
		rules.addAll(RARE, RARE_MOBS);
		rules.addAll(MINIBOSS, MINIBOSSES);
		for (String n : customNames) {
			rules.add(n, CUSTOM);
		}
	}

	// ------------------------------------------------------------------ your own list

	public List<String> customNames() {
		return Collections.unmodifiableList(customNames);
	}

	/** Adds a name to "My list". False if it was already there or the list is full. */
	public boolean addCustom(String name) {
		String n = name.trim();
		if (n.isEmpty() || customNames.size() >= MAX_CUSTOM) {
			return false;
		}
		for (String s : customNames) {
			if (s.equalsIgnoreCase(n)) {
				return false;
			}
		}
		customNames.add(n);
		rebuildRules();
		ConfigManager.markDirty();
		return true;
	}

	public boolean removeCustom(String name) {
		boolean removed = customNames.removeIf(s -> s.equalsIgnoreCase(name.trim()));
		if (removed) {
			rebuildRules();
			ConfigManager.markDirty();
		}
		return removed;
	}

	@Override
	public void saveData(JsonObject out) {
		JsonArray a = new JsonArray();
		customNames.forEach(a::add);
		out.add("custom", a);
	}

	@Override
	public void loadData(JsonObject in) {
		customNames.clear();
		JsonElement el = in.get("custom");
		if (el != null && el.isJsonArray()) {
			for (JsonElement e : el.getAsJsonArray()) {
				if (e.isJsonPrimitive() && customNames.size() < MAX_CUSTOM) {
					customNames.add(e.getAsString());
				}
			}
		}
		rebuildRules();
	}

	// ------------------------------------------------------------------ scan

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % SCAN_TICKS != 0) {
			return;
		}
		if (mc.level == null || mc.player == null || (!SkyblockContext.onSkyblock() && !anyIslandForTest)) {
			if (MobGlow.active) {
				MobGlow.clear();
			}
			return;
		}
		boolean mines = anyIslandForTest || SkyblockContext.island() == Island.DWARVEN_MINES;
		enabled[ICE_WALKER] = iceWalkers.get() && mines;
		enabled[RARE] = rare.get();
		enabled[MINIBOSS] = minibosses.get();
		enabled[CUSTOM] = custom.get() && !customNames.isEmpty();
		enabled[PEST] = pests.get() && (anyIslandForTest || SkyblockContext.island() == Island.GARDEN);
		float s = (float) (strength.get() / 100.0);
		boxed[ICE_WALKER] = ColorMath.scale(iceColor.get(), s);
		boxed[RARE] = ColorMath.scale(rareColor.get(), s);
		boxed[MINIBOSS] = ColorMath.scale(minibossColor.get(), s);
		boxed[CUSTOM] = ColorMath.scale(customColor.get(), s);
		boxed[PEST] = ColorMath.scale(pestColor.get(), s);
		scan(mc);
	}

	private void scan(Minecraft mc) {
		stands.clear();
		mobs.clear();
		double maxSq = range.get() * range.get();
		Vec3 me = mc.player.position();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e.distanceToSqr(me) > maxSq) {
				continue;
			}
			if (e instanceof ArmorStand) {
				if (e.hasCustomName()) {
					stands.add(e);
				}
			} else if (e instanceof LivingEntity le && e != mc.player && le.isAlive()
					&& (!(e instanceof Player p) || NpcNames.isNpcUuid(p.getUUID()))) {
				mobs.add(le); // Hypixel builds some mobs out of fake players
			}
		}
		Int2ObjectOpenHashMap<Integer> table = MobGlow.begin();
		java.util.Arrays.fill(counts, 0);
		for (Entity stand : stands) {
			String name = TextUtil.clean(stand.getCustomName().getString()).toLowerCase(Locale.ROOT);
			int g = rules.match(name, enabled);
			if (g < 0) {
				continue;
			}
			LivingEntity mob = mobUnder(stand);
			if (mob != null && !table.containsKey(mob.getId())) {
				table.put(mob.getId(), boxed[g]);
				counts[g]++;
				if (g == RARE && rareAlert.get() && alerted.add(mob.getId())) {
					alert(mc, MobRules.shortName(TextUtil.clean(stand.getCustomName().getString())), mob, me);
				}
			}
		}
		for (LivingEntity mob : mobs) {
			// Some mobs carry their name themselves instead of on a stand
			if (mob.hasCustomName() && !table.containsKey(mob.getId())) {
				int g = rules.match(TextUtil.clean(mob.getCustomName().getString()).toLowerCase(Locale.ROOT), enabled);
				if (g >= 0) {
					table.put(mob.getId(), boxed[g]);
					counts[g]++;
				}
			}
		}
		MobGlow.publish();
	}

	/** The mob the name stand floats over: closest sideways, with the stand a bit above its head. */
	private LivingEntity mobUnder(Entity stand) {
		LivingEntity best = null;
		double bestScore = Double.MAX_VALUE;
		for (LivingEntity m : mobs) {
			double dx = m.getX() - stand.getX();
			double dz = m.getZ() - stand.getZ();
			double side = dx * dx + dz * dz;
			double dy = stand.getY() - m.getY();
			double h = m.getBbHeight();
			if (side > 1.2 * 1.2 || dy < -0.5 || dy > h + 3.0) {
				continue;
			}
			double score = side + Math.abs(dy - h) * 0.25;
			if (score < bestScore) {
				bestScore = score;
				best = m;
			}
		}
		return best;
	}

	private void alert(Minecraft mc, String name, Entity mob, Vec3 me) {
		long dist = Math.round(Math.sqrt(mob.distanceToSqr(me)));
		mc.player.sendSystemMessage(Component.literal("[Polychrome] ").withStyle(ChatFormatting.LIGHT_PURPLE)
				.append(Component.literal("Rare mob nearby: ").withStyle(ChatFormatting.GRAY))
				.append(Component.literal(name).withStyle(ChatFormatting.GOLD))
				.append(Component.literal(" (" + dist + "m)").withStyle(ChatFormatting.GRAY)));
	}

	// ------------------------------------------------------------------ smoke test helpers

	/** Mobs highlighted in the last scan, per group. */
	public int count(int group) {
		return counts[group];
	}

	public void setAnyIslandForTest(boolean value) {
		anyIslandForTest = value;
	}
}

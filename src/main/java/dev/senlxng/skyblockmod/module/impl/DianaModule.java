package dev.senlxng.skyblockmod.module.impl;

import dev.senlxng.skyblockmod.events.DianaBurrows;
import dev.senlxng.skyblockmod.events.DianaEvent;
import dev.senlxng.skyblockmod.events.DianaState;
import dev.senlxng.skyblockmod.events.ElectionService;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.LocationListener;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.skyblock.Island;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import dev.senlxng.skyblockmod.ui.Alerts;
import dev.senlxng.skyblockmod.ui.Direction;
import dev.senlxng.skyblockmod.waypoint.Waypoint;
import dev.senlxng.skyblockmod.waypoint.WaypointService;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * Diana helper. One use of the spade is enough for a burrow guess (its trail is a curve that
 * ends at the burrow, see {@link dev.senlxng.skyblockmod.events.DianaGuess}). Burrows near you
 * are confirmed by their own particles, which also say what's in them. Both get waypoints (places,
 * so Waypoints' "Show through blocks" setting applies): guesses a flat 3x3 outline, confirmed
 * burrows the exact block. A small box shows where to go next. Only reads what the game is sent;
 * you walk, aim, warp and dig yourself.
 */
public final class DianaModule extends Module implements TickListener, MessageListener, LocationListener {
	public static final String SOURCE = "diana";
	private static final int EVERY_TICKS = 5;
	private static final int SNAP_SIDE = 2;
	private static final int SNAP_UP = 6;
	/** Uses in a row without any trail before we say something. */
	private static final int SILENT_USES = 3;

	private static DianaModule instance;

	private final BooleanSetting guesses = add(new BooleanSetting("guesses", "Burrow guesses",
			"Use the spade once: a flat 3x3 outline and a beam mark where its trail ends", true));
	private final BooleanSetting burrows = add(new BooleanSetting("burrows", "Confirmed burrows",
			"Mark burrows whose particles you can see (hold the spade), with their type", true));
	private final BooleanSetting sayGuess = add(new BooleanSetting("say_guess", "Guess in chat",
			"Also write each new guess in chat", false));
	private final BooleanSetting hints = add(new BooleanSetting("hints", "Hints",
			"Say when a trail couldn't be used, or when nothing is at the guess", true));
	private final ColorSetting guessColor = add(new ColorSetting("guess_color", "Guess colour",
			"Colour of burrow guesses", 0xFFFFFFFF));
	private final ColorSetting startColor = add(new ColorSetting("start_color", "Start burrow colour",
			"Colour of burrows that start a chain", 0xFF55FF55));
	private final ColorSetting mobColor = add(new ColorSetting("mob_color", "Mob burrow colour",
			"Colour of burrows with a mob", 0xFFFF5555));
	private final ColorSetting treasureColor = add(new ColorSetting("treasure_color", "Treasure burrow colour",
			"Colour of burrows with treasure", 0xFFFFC21A));

	private final TextBoxElement hud = addHud(new TextBoxElement("diana", "Diana", 0f, 0.25f,
			"Next: Mob burrow ↗ 43m", "Burrows found: 2", "Chain: 2/4"));
	private final String[] lines = new String[3];
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

	// Spades on the hotbar; looked at again only when a stack changes
	private final ItemStack[] hotbar = new ItemStack[9];
	private final boolean[] spade = new boolean[9];

	/** Only compared, to notice a new lobby (another Hub has the same island name). */
	private Level level;
	private int ticks;
	private int triedPoints;
	private boolean trailPending;
	private boolean trailGuessed;
	private int silentUses;
	private boolean toldSilent;
	/** The guess stands on a block we could check (that part of the map was loaded). */
	private boolean snapped;

	// What the waypoints show now
	private int shownVersion = -1;
	private DianaBurrows.Burrow shownNext;
	private int shownSettings;
	private boolean testMode;

	public DianaModule() {
		super("diana", "Diana Burrows",
				"Burrow guesses from one spade use, confirmed burrows with their type, and where to go next", Category.EVENTS);
		if (instance == null) {
			instance = this;
			// Only remember what you did; never changes what happens (always PASS)
			UseItemCallback.EVENT.register((player, lvl, hand) -> {
				instance.onUse(player, lvl);
				return InteractionResult.PASS;
			});
			// Using a spade on grass counts as "used on a block", so the event above doesn't come
			UseBlockCallback.EVENT.register((player, lvl, hand, hit) -> {
				instance.onUse(player, lvl);
				return InteractionResult.PASS;
			});
			AttackBlockCallback.EVENT.register((player, lvl, hand, at, side) -> {
				if (DianaState.listening && instance.mine(player, lvl) && instance.holdingSpade(player)) {
					DianaState.digging(at.getX(), at.getY(), at.getZ(), System.currentTimeMillis());
				}
				return InteractionResult.PASS;
			});
		}
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		DianaState.stop();
		forget();
		level = null;
		java.util.Arrays.fill(hotbar, null);
	}

	/** Forgets everything about places (new lobby or island). */
	private void forget() {
		DianaState.clearPlaces();
		WaypointService.removeSource(SOURCE);
		hud.clear();
		trailPending = false;
		trailGuessed = false;
		triedPoints = 0;
		silentUses = 0;
		toldSilent = false;
		snapped = false;
		shownVersion = -1;
		shownNext = null;
	}

	@Override
	public void onLocationChange(Island from, Island to) {
		forget();
	}

	// ------------------------------------------------------------------ what you do

	private boolean mine(Player player, Level lvl) {
		return isEnabled() && lvl.isClientSide() && player == Minecraft.getInstance().player;
	}

	private boolean holdingSpade(Player player) {
		int slot = player.getInventory().getSelectedSlot();
		return slot >= 0 && slot < spade.length && spade[slot];
	}

	private void onUse(Player player, Level lvl) {
		if (DianaState.listening && guesses.get() && mine(player, lvl) && holdingSpade(player)) {
			use(player);
		}
	}

	private void use(Player player) {
		long now = System.currentTimeMillis();
		if (trailPending && !DianaState.trailOpen(now)) {
			endTrail(); // the last one ended between two ticks
		}
		DianaState.used(player.getX(), player.getEyeY(), player.getZ(), player.getYRot(), player.getXRot(), now);
		if (DianaState.TRAIL.count() == 0) {
			triedPoints = 0;
			trailGuessed = false;
		}
		trailPending = true;
	}

	// ------------------------------------------------------------------ tick

	@Override
	public void onTick(Minecraft mc) {
		if (mc.level != level) {
			level = mc.level;
			forget();
		}
		if (mc.player == null || mc.level == null) {
			DianaState.listening = false;
			return;
		}
		if (trailPending) {
			readTrail(mc, System.currentTimeMillis());
		}
		if (++ticks % EVERY_TICKS != 0) {
			return;
		}
		boolean here = SkyblockContext.island() == Island.HUB || testMode;
		DianaState.listening = here && spadeOnHotbar(mc);
		if (!here) {
			return;
		}
		long now = System.currentTimeMillis();
		if (DianaState.listening && !testMode) {
			ElectionService.tick(now); // only downloads every 20 minutes
		}
		if (!snapped && DianaState.BURROWS.hasGuess()) {
			snapGuess(mc);
		}
		boolean nothingThere = DianaState.BURROWS.tick(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
				holdingSpade(mc.player), now);
		if (nothingThere && hints.get()) {
			Alerts.chat("Diana: no burrow at the guess. Use the spade again.", ChatFormatting.GRAY);
		}
		show(mc);
	}

	private boolean spadeOnHotbar(Minecraft mc) {
		boolean any = false;
		for (int i = 0; i < hotbar.length; i++) {
			ItemStack s = mc.player.getInventory().getItem(i);
			if (s != hotbar[i]) {
				hotbar[i] = s;
				spade[i] = DianaState.isSpade(s);
			}
			any |= spade[i];
		}
		return any;
	}

	/** New trail particles since last time: try again. */
	private void readTrail(Minecraft mc, long now) {
		int n = DianaState.TRAIL.count();
		if (n != triedPoints) {
			triedPoints = n;
			double[] end = DianaState.TRAIL.steady();
			if (end != null) {
				trailGuessed = true;
				newGuess(mc, end, now);
			}
		}
		if (!DianaState.trailOpen(now)) {
			endTrail();
		}
	}

	private void endTrail() {
		trailPending = false;
		if (DianaState.TRAIL.count() == 0) {
			// A click during the cooldown shows no trail, so once or twice means nothing
			if (++silentUses >= SILENT_USES && !toldSilent && hints.get()) {
				toldSilent = true;
				Alerts.chat("Diana: no spade trail seen. Hypixel's /particlequality may be too low.", ChatFormatting.GRAY);
			}
			return;
		}
		silentUses = 0;
		if (!trailGuessed && hints.get()) {
			Alerts.chat("Diana: that trail was too short or unclear for a guess. Use the spade again.", ChatFormatting.GRAY);
		}
	}

	private void newGuess(Minecraft mc, double[] end, long now) {
		pos.set((int) Math.floor(end[0]), (int) Math.floor(end[1] - 0.5), (int) Math.floor(end[2]));
		snapped = toGrass(mc);
		var result = DianaState.BURROWS.guess(pos.getX(), pos.getY(), pos.getZ(), now);
		if (result == DianaBurrows.GuessResult.NEW && sayGuess.get()) {
			Alerts.chat("Diana: burrow guess at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + " ("
					+ metres(mc, pos.getX(), pos.getZ()) + "m)", ChatFormatting.GOLD);
		}
	}

	private void snapGuess(Minecraft mc) {
		DianaBurrows b = DianaState.BURROWS;
		pos.set(b.guessX(), b.guessY(), b.guessZ());
		if (toGrass(mc)) {
			snapped = true;
			b.moveGuess(pos.getX(), pos.getY(), pos.getZ());
		}
	}

	/**
	 * Burrows are only on grass: moves {@link #pos} to the nearest grass block with room above it
	 * (none close by: stays). Returns false if that part of the map isn't loaded yet.
	 */
	private boolean toGrass(Minecraft mc) {
		int x = pos.getX();
		int y = pos.getY();
		int z = pos.getZ();
		for (int cx = x - SNAP_SIDE >> 4; cx <= x + SNAP_SIDE >> 4; cx++) {
			for (int cz = z - SNAP_SIDE >> 4; cz <= z + SNAP_SIDE >> 4; cz++) {
				if (!mc.level.hasChunk(cx, cz)) {
					return false;
				}
			}
		}
		int best = Integer.MAX_VALUE;
		int bx = x;
		int by = y;
		int bz = z;
		for (int dx = -SNAP_SIDE; dx <= SNAP_SIDE; dx++) {
			for (int dz = -SNAP_SIDE; dz <= SNAP_SIDE; dz++) {
				for (int dy = -SNAP_UP; dy <= SNAP_UP; dy++) {
					int d = dx * dx + dz * dz + dy * dy;
					if (d < best && mc.level.getBlockState(pos.set(x + dx, y + dy, z + dz)).is(Blocks.GRASS_BLOCK)
							&& mc.level.getBlockState(pos.set(x + dx, y + dy + 1, z + dz))
							.getCollisionShape(mc.level, pos).isEmpty()) {
						best = d;
						bx = x + dx;
						by = y + dy;
						bz = z + dz;
					}
				}
			}
		}
		pos.set(bx, by, bz);
		return true;
	}

	// ------------------------------------------------------------------ chat

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar || SkyblockContext.island() != Island.HUB && !testMode) {
			return;
		}
		long now = System.currentTimeMillis();
		DianaEvent.Line line = DianaState.EVENT.onChat(TextUtil.clean(message.getString()), now);
		Minecraft mc = Minecraft.getInstance();
		if (line == DianaEvent.Line.EVENT_OFF) {
			DianaState.BURROWS.clear();
		} else if (line == DianaEvent.Line.BURROW_DUG && DianaState.dugJustNow(now)) {
			DianaState.BURROWS.dug(DianaState.digX(), DianaState.digY(), DianaState.digZ(), true, now);
		} else if (line == DianaEvent.Line.BURROW_DUG && mc.player != null) {
			DianaState.BURROWS.dug(mc.player.getBlockX(), mc.player.getBlockY() - 1, mc.player.getBlockZ(), false, now);
		}
	}

	// ------------------------------------------------------------------ waypoints and the box

	private void show(Minecraft mc) {
		DianaBurrows b = DianaState.BURROWS;
		DianaBurrows.Burrow next = burrows.get() ? b.nearest(mc.player.getX(), mc.player.getZ()) : null;
		boolean guess = guesses.get() && b.hasGuess();
		int settings = (burrows.get() ? 1 : 0) + (guess ? 2 : 0);
		settings = settings * 31 + guessColor.get();
		settings = settings * 31 + startColor.get();
		settings = settings * 31 + mobColor.get();
		settings = settings * 31 + treasureColor.get();
		if (b.version() != shownVersion || next != shownNext || settings != shownSettings) {
			shownVersion = b.version();
			shownNext = next;
			shownSettings = settings;
			List<Waypoint> list = new ArrayList<>(); // only when something changed
			if (burrows.get()) {
				for (DianaBurrows.Burrow r : b.all()) {
					if (r.confirmed()) {
						list.add(new Waypoint(r == next ? "Next: " + r.type.label : r.type.label, SOURCE,
								r.x + 0.5, r.y + 1, r.z + 0.5, color(r.type), 0));
					}
				}
			}
			if (guess) {
				list.add(new Waypoint(next == null ? "Next: burrow guess" : "Burrow guess", SOURCE,
						b.guessX() + 0.5, b.guessY() + 1, b.guessZ() + 0.5, guessColor.get(), 0, false, true));
			}
			WaypointService.replaceSource(SOURCE, list);
		}
		if (next == null && !guess) {
			hud.clear();
			return;
		}
		int x = next != null ? next.x : b.guessX();
		int z = next != null ? next.z : b.guessZ();
		int n = 0;
		lines[n++] = "Next: " + (next != null ? next.type.label : "burrow guess") + " "
				+ Direction.arrow(x + 0.5 - mc.player.getX(), z + 0.5 - mc.player.getZ(), mc.player.getYRot())
				+ " " + metres(mc, x, z) + "m";
		if (next != null) {
			lines[n++] = "Burrows found: " + b.confirmedCount() + (guess ? " + 1 guess" : "");
		}
		if (DianaState.EVENT.chainLength() > 0) {
			lines[n++] = "Chain: " + DianaState.EVENT.chain() + "/" + DianaState.EVENT.chainLength();
		}
		hud.accent = next != null ? color(next.type) : guessColor.get();
		hud.setLines(lines, n, mc.font);
	}

	private int color(DianaBurrows.Type type) {
		return switch (type) {
			case START -> startColor.get();
			case MOB -> mobColor.get();
			case TREASURE -> treasureColor.get();
		};
	}

	private static long metres(Minecraft mc, int x, int z) {
		return Math.round(Math.hypot(x + 0.5 - mc.player.getX(), z + 0.5 - mc.player.getZ()));
	}

	// ------------------------------------------------------------------ smoke test

	/** Works outside the Hub too; off again = forgets everything from the test. */
	public void setTestMode(boolean v) {
		testMode = v;
		DianaState.listening = false;
		DianaState.EVENT.reset();
		forget();
	}

	public TextBoxElement hudForTest() {
		return hud;
	}
}

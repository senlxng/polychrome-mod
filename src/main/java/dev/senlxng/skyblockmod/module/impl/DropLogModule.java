package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.combat.CombatText;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.hud.TextBoxElement;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.MessageListener;
import dev.senlxng.skyblockmod.module.listener.TickListener;
import dev.senlxng.skyblockmod.module.setting.NumberSetting;
import dev.senlxng.skyblockmod.price.ItemValue;
import dev.senlxng.skyblockmod.skyblock.SkyblockContext;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Logs every rare drop ("RARE DROP!", "CRAZY RARE DROP!", "PET DROP!"...) with the time and
 * what it's worth. The last few are shown in a box; {@code /polychrome drops} lists more.
 * Kept across restarts (last 200).
 */
public final class DropLogModule extends Module implements MessageListener, TickListener {
	public static final int MAX = 200;

	/** One logged drop. */
	public record Entry(long time, String rarity, String item, int count, double value) {
	}

	private final NumberSetting shown = add(new NumberSetting(
			"shown", "Drops in the box", "How many recent drops the box lists (0 = no box)", 4, 0, 10, 1, ""));
	private final NumberSetting hideAfter = add(new NumberSetting(
			"hide_after", "Hide box after", "Hide the box this long after the last drop", 10, 1, 120, 1, " min"));

	private final TextBoxElement hud = addHud(new TextBoxElement("drops", "Drop Log", 0f, 0.05f,
			"Rare drops", "12:34  Foul Flesh  72.6k", "12:31  Scythe Blade  12.1M"));
	private final List<Entry> log = new ArrayList<>();
	private final String[] lines = new String[11];
	private int version;
	private int shownVersion = -1;
	private int ticks;

	public DropLogModule() {
		super("drop_log", "Drop Log", "Every rare drop with time and value; /polychrome drops lists them", Category.COMBAT);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	@Override
	protected void onDisable() {
		hud.clear();
	}

	public List<Entry> log() {
		return Collections.unmodifiableList(log);
	}

	@Override
	public void onGameMessage(Component message, boolean actionBar) {
		if (actionBar || (!SkyblockContext.onSkyblock() && !testMode)) {
			return;
		}
		CombatText.Drop d = CombatText.drop(TextUtil.clean(message.getString()));
		if (d != null) {
			add(d);
		}
	}

	/** Logs a drop (also used by the smoke test). */
	public void add(CombatText.Drop d) {
		double unit = ItemValue.sellByName(d.item());
		log.add(new Entry(System.currentTimeMillis(), d.rarity(), d.item(), d.count(), Double.isNaN(unit) ? Double.NaN : unit * d.count()));
		while (log.size() > MAX) {
			log.remove(0);
		}
		version++;
		ConfigManager.markDirty();
	}

	@Override
	public void saveData(JsonObject out) {
		JsonArray a = new JsonArray();
		for (Entry e : log) {
			JsonObject o = new JsonObject();
			o.addProperty("t", e.time());
			o.addProperty("r", e.rarity());
			o.addProperty("i", e.item());
			o.addProperty("n", e.count());
			if (!Double.isNaN(e.value())) {
				o.addProperty("v", e.value());
			}
			a.add(o);
		}
		out.add("log", a);
	}

	@Override
	public void loadData(JsonObject in) {
		log.clear();
		JsonElement el = in.get("log");
		if (el != null && el.isJsonArray()) {
			for (JsonElement x : el.getAsJsonArray()) {
				JsonObject o = x.getAsJsonObject();
				log.add(new Entry(o.get("t").getAsLong(), o.get("r").getAsString(), o.get("i").getAsString(),
						o.get("n").getAsInt(), o.has("v") ? o.get("v").getAsDouble() : Double.NaN));
			}
		}
		version++;
	}

	public void clear() {
		log.clear();
		version++;
		ConfigManager.markDirty();
	}

	/** "12:34" for a time. */
	public static String clock(long time) {
		LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(time), ZoneId.systemDefault());
		return String.format(java.util.Locale.ROOT, "%02d:%02d", t.getHour(), t.getMinute());
	}

	@Override
	public void onTick(Minecraft mc) {
		if (++ticks % 20 != 0) {
			return;
		}
		int show = (int) Math.round(shown.get());
		boolean recent = !log.isEmpty()
				&& System.currentTimeMillis() - log.get(log.size() - 1).time() < hideAfter.get() * 60_000;
		if (show == 0 || !recent || !SkyblockContext.onSkyblock() && !testMode) {
			hud.clear();
			shownVersion = -1;
			return;
		}
		if (version == shownVersion && hud.hasContent()) {
			return;
		}
		shownVersion = version;
		int n = 0;
		lines[n++] = "Rare drops";
		for (int i = log.size() - 1; i >= 0 && n <= show; i--) {
			Entry e = log.get(i);
			lines[n++] = clock(e.time()) + "  " + (e.count() > 1 ? e.count() + "× " : "") + e.item()
					+ (Double.isNaN(e.value()) ? "" : "  " + TextUtil.formatCompact(e.value()));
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

package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.chat.BuiltInFilters;
import dev.senlxng.skyblockmod.chat.ChatHide;
import dev.senlxng.skyblockmod.chat.ChatRules;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ChatFilterListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
import dev.senlxng.skyblockmod.module.setting.ColorSetting;
import dev.senlxng.skyblockmod.chat.OwnMessage;
import net.minecraft.client.Minecraft;
import dev.senlxng.skyblockmod.skyblock.TextUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.time.LocalTime;

/**
 * Chat filters and chat format.
 *
 * <p>Filters: switch on ready-made ones (e.g. "0 coins as interest") or add your own with
 * {@code /polychrome filter add <text>} (or {@code regex:<pattern>}). Hidden lines are
 * still read by every tracker first. Format: optional timestamps in front of chat lines.
 */
public final class ChatModule extends Module implements ChatFilterListener {
	private final BooleanSetting zeroInterest = add(new BooleanSetting(
			"zero_interest", "Hide 0-coin interest", "Hide \"you earned 0 coins as interest\" bank messages", true));
	private final BooleanSetting lobbyJoins = add(new BooleanSetting(
			"lobby_joins", "Hide lobby joins", "Hide \"... joined the lobby!\" messages", true));
	private final BooleanSetting abilityDamage = add(new BooleanSetting(
			"ability_damage", "Hide ability damage", "Hide \"Your Implosion hit 3 enemies for ...\"", false));
	private final BooleanSetting blocksInWay = add(new BooleanSetting(
			"blocks_in_way", "Hide \"blocks in the way\"", "Hide \"There are blocks in the way!\"", false));
	private final BooleanSetting profileInfo = add(new BooleanSetting(
			"profile_info", "Hide profile lines", "Hide \"Profile ID: ...\" and \"You are playing on profile ...\"", false));
	private final BooleanSetting killCombo = add(new BooleanSetting(
			"kill_combo", "Hide kill combo", "Hide Kill Combo messages", false));
	private final BooleanSetting custom = add(new BooleanSetting(
			"custom", "My filters", "Hide lines matching your own rules (/polychrome filter add)", true));
	private final ChoiceSetting repeats = add(new ChoiceSetting(
			"repeats", "Hide repeats", "Hide a message that's exactly the same as one shown a moment ago", 0,
			"Off", "Within 10 s", "Within 1 min", "Within 5 min"));
	private static final long[] REPEAT_MS = {0, 10_000, 60_000, 300_000};
	private final ChatHide.Repeats seenLines = new ChatHide.Repeats();
	private final ChatHide.Buttons buttons = new ChatHide.Buttons();
	private int repeatsHidden;
	private final ChoiceSetting timestamps = add(new ChoiceSetting(
			"timestamps", "Timestamps", "Put the time in front of chat lines", 0, "Off", "12:34", "12:34:56"));

	private final BooleanSetting ownHighlight = add(new BooleanSetting(
			"own_highlight", "Highlight my messages", "Mark chat lines you sent with a coloured bar", true));
	private final ColorSetting ownColor = add(new ColorSetting(
			"own_color", "My messages colour", "Colour of the bar in front of your own messages", 0xFFFF7EC8));

	private final ChatRules rules = new ChatRules();
	private final boolean[] builtIn = new boolean[BuiltInFilters.Filter.values().length];
	private final int[] builtInHits = new int[BuiltInFilters.Filter.values().length];
	private int hiddenCount;

	public ChatModule() {
		super("chat", "Chat", "Chat filters (ready-made and your own) and timestamps", Category.GENERAL);
	}

	@Override
	public boolean enabledByDefault() {
		return true;
	}

	public ChatRules rules() {
		return rules;
	}

	/** Call after changing the rules from a command. */
	public void rulesChanged() {
		ConfigManager.markDirty();
	}

	public int hiddenCount() {
		return hiddenCount;
	}

	public int builtInHits(BuiltInFilters.Filter f) {
		return builtInHits[f.ordinal()];
	}

	@Override
	public void saveData(JsonObject out) {
		JsonArray a = new JsonArray();
		for (ChatRules.Rule r : rules.all()) {
			a.add(r.text);
		}
		out.add("rules", a);
	}

	@Override
	public void loadData(JsonObject in) {
		rules.clear();
		JsonElement el = in.get("rules");
		if (el != null && el.isJsonArray()) {
			for (JsonElement e : el.getAsJsonArray()) {
				if (e.isJsonPrimitive()) {
					rules.add(e.getAsString()); // a broken rule is skipped
				}
			}
		}
	}

	@Override
	public boolean hideMessage(Component message, boolean actionBar) {
		if (actionBar) {
			return false;
		}
		builtIn[BuiltInFilters.Filter.ZERO_INTEREST.ordinal()] = zeroInterest.get();
		builtIn[BuiltInFilters.Filter.LOBBY_JOINS.ordinal()] = lobbyJoins.get();
		builtIn[BuiltInFilters.Filter.ABILITY_DAMAGE.ordinal()] = abilityDamage.get();
		builtIn[BuiltInFilters.Filter.BLOCKS_IN_WAY.ordinal()] = blocksInWay.get();
		builtIn[BuiltInFilters.Filter.PROFILE_INFO.ordinal()] = profileInfo.get();
		builtIn[BuiltInFilters.Filter.KILL_COMBO.ordinal()] = killCombo.get();
		String line = TextUtil.clean(message.getString()).trim();
		BuiltInFilters.Filter f = BuiltInFilters.match(line, builtIn);
		if (f != null) {
			builtInHits[f.ordinal()]++;
			hiddenCount++;
			return true;
		}
		if (custom.get() && rules.match(line) != null) {
			hiddenCount++;
			return true;
		}
		long window = REPEAT_MS[repeats.index()];
		if (window > 0 && !line.isEmpty() && seenLines.repeated(line, System.currentTimeMillis(), window)) {
			hiddenCount++;
			repeatsHidden++;
			return true;
		}
		return false;
	}

	/** The rules behind the ✖ "hide messages like this" buttons. */
	public ChatHide.Buttons buttons() {
		return buttons;
	}

	public int repeatsHidden() {
		return repeatsHidden;
	}

	/** Smoke test: 0 = off, 1 = 10 s, 2 = 1 min, 3 = 5 min. */
	public void setRepeatsForTest(int index) {
		repeats.setIndex(index);
		seenLines.clear();
	}

	@Override
	public Component formatMessage(Component message, boolean actionBar) {
		if (actionBar) {
			return message;
		}
		if (ownHighlight.get()) {
			Minecraft mc = Minecraft.getInstance();
			String me = mc.player != null ? mc.player.getName().getString() : null;
			if (OwnMessage.isMine(TextUtil.clean(message.getString()), me)) {
				message = Component.literal("▍ ").withColor(ownColor.get() & 0xFFFFFF).append(message);
			}
		}
		int t = timestamps.index();
		if (t == 0) {
			return message;
		}
		LocalTime now = LocalTime.now();
		String time = t == 1
				? String.format(java.util.Locale.ROOT, "%02d:%02d", now.getHour(), now.getMinute())
				: String.format(java.util.Locale.ROOT, "%02d:%02d:%02d", now.getHour(), now.getMinute(), now.getSecond());
		return Component.literal("[" + time + "] ").withStyle(ChatFormatting.DARK_GRAY).append(message);
	}

	/** Smoke test: 0 = off, 1 = minutes, 2 = seconds. */
	public void setTimestampsForTest(int index) {
		timestamps.setIndex(index);
	}
}

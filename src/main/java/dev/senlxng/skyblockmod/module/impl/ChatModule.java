package dev.senlxng.skyblockmod.module.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.senlxng.skyblockmod.chat.BuiltInFilters;
import dev.senlxng.skyblockmod.chat.ChatRules;
import dev.senlxng.skyblockmod.config.ConfigManager;
import dev.senlxng.skyblockmod.module.Category;
import dev.senlxng.skyblockmod.module.Module;
import dev.senlxng.skyblockmod.module.listener.ChatFilterListener;
import dev.senlxng.skyblockmod.module.setting.BooleanSetting;
import dev.senlxng.skyblockmod.module.setting.ChoiceSetting;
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
	private final ChoiceSetting timestamps = add(new ChoiceSetting(
			"timestamps", "Timestamps", "Put the time in front of chat lines", 0, "Off", "12:34", "12:34:56"));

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
		return false;
	}

	@Override
	public Component formatMessage(Component message, boolean actionBar) {
		int t = timestamps.index();
		if (actionBar || t == 0) {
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

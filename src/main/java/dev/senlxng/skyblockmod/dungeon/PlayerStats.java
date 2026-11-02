package dev.senlxng.skyblockmod.dungeon;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * A player's dungeon numbers from Hypixel's public API answers (player + SkyBlock profiles).
 * Pure Java; bad or missing data gives NaN / -1, never an exception.
 */
public final class PlayerStats {
	public double cataLevel = Double.NaN;
	public long secrets = -1;
	/** Weapon and armour; null until a profile was read. */
	public Gear gear;

	private PlayerStats() {
	}

	/** @param uuid without dashes */
	public static PlayerStats parse(String playerJson, String profilesJson, String uuid) {
		PlayerStats s = new PlayerStats();
		try {
			if (playerJson != null) {
				JsonObject p = JsonParser.parseString(playerJson).getAsJsonObject().getAsJsonObject("player");
				if (p != null && p.has("achievements")) {
					JsonElement th = p.getAsJsonObject("achievements").get("skyblock_treasure_hunter");
					if (th != null) {
						s.secrets = th.getAsLong();
					}
				}
			}
			if (profilesJson != null) {
				var profiles = JsonParser.parseString(profilesJson).getAsJsonObject().getAsJsonArray("profiles");
				if (profiles != null) {
					for (JsonElement el : profiles) {
						JsonObject prof = el.getAsJsonObject();
						if (!prof.has("selected") || !prof.get("selected").getAsBoolean()) {
							continue;
						}
						JsonObject member = prof.getAsJsonObject("members").getAsJsonObject(uuid);
						s.gear = Gear.parse(member);
						JsonObject cata = member.getAsJsonObject("dungeons").getAsJsonObject("dungeon_types")
								.getAsJsonObject("catacombs");
						s.cataLevel = Catacombs.level(cata.get("experience").getAsDouble());
					}
				}
			}
		} catch (RuntimeException e) {
			// missing parts: keep what we have
		}
		return s;
	}
}

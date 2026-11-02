package dev.senlxng.skyblockmod.price;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.senlxng.skyblockmod.QuietLog;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the SkyBlock item id (and pet / book / rune details) from an item's
 * {@code minecraft:custom_data}. Hypixel puts {@code id}, {@code petInfo},
 * {@code enchantments} and {@code runes} there. Results should be cached per stack.
 */
public final class ItemKeyReader {
	private static final Pattern PET_LEVEL = Pattern.compile("\\[Lvl (\\d+)]");

	private ItemKeyReader() {
	}

	/** Price keys for this stack, or null if it isn't a SkyBlock item. */
	public static PriceKeys read(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null || data.isEmpty()) {
			return null;
		}
		CompoundTag tag = data.copyTag();
		String id = tag.getStringOr("id", "");
		if (id.isEmpty()) {
			return null;
		}
		dev.senlxng.skyblockmod.debug.Seen.mark(dev.senlxng.skyblockmod.debug.Seen.What.ITEM_DATA);

		String petType = null;
		String petTier = null;
		int petLevel = -1;
		if (id.equals("PET")) {
			String petInfo = tag.getStringOr("petInfo", "");
			if (!petInfo.isEmpty()) {
				try {
					JsonObject o = JsonParser.parseString(petInfo).getAsJsonObject();
					petType = string(o, "type");
					petTier = string(o, "tier");
				} catch (Exception e) {
					QuietLog.warnOnce("pet-info", "Could not read pet info: " + petInfo, e);
				}
			}
			Matcher m = PET_LEVEL.matcher(stack.getHoverName().getString());
			if (m.find()) {
				petLevel = Integer.parseInt(m.group(1));
			}
		}

		String enchant = null;
		int enchantLevel = 0;
		if (id.equals("ENCHANTED_BOOK")) {
			CompoundTag enchants = tag.getCompoundOrEmpty("enchantments");
			if (enchants.keySet().size() == 1) { // books with several enchants have no single price
				enchant = enchants.keySet().iterator().next();
				enchantLevel = enchants.getIntOr(enchant, 0);
			}
		}

		String rune = null;
		int runeLevel = 0;
		if (id.equals("RUNE") || id.equals("UNIQUE_RUNE")) {
			CompoundTag runes = tag.getCompoundOrEmpty("runes");
			if (runes.keySet().size() == 1) {
				rune = runes.keySet().iterator().next();
				runeLevel = runes.getIntOr(rune, 0);
			}
		}
		return PriceKeys.build(id, petType, petTier, petLevel, enchant, enchantLevel, rune, runeLevel);
	}

	private static String string(JsonObject o, String key) {
		JsonElement e = o.get(key);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
	}
}

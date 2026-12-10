package dev.senlxng.skyblockmod.itemlist;

import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import dev.senlxng.skyblockmod.QuietLog;
import dev.senlxng.skyblockmod.price.PriceFormat;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.TooltipDisplay;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

/**
 * Turns item list entries into ItemStacks to draw, built lazily (only for slots on screen)
 * and kept until the item list or the server connection changes. Each stack carries the
 * SkyBlock id in custom data, so the Item Prices tooltip lines work on it too.
 */
public final class ItemStacks {
	private static ItemStack[] cache = new ItemStack[0];
	/** Plain items (vanilla recipe ingredients not in the list), built once each. */
	private static final java.util.Map<String, ItemStack> PLAIN = new java.util.HashMap<>();
	/** List items with their full NEU description as lore, built once the file is downloaded. */
	private static final java.util.Map<String, ItemStack> FULL = new java.util.HashMap<>();
	private static int cacheVersion = -1;
	private static Object cacheConnection;
	private static Object cacheMissingModel;
	private static final Identifier MISSING_MODEL = Identifier.fromNamespaceAndPath("polychrome", "definitely_missing");

	private ItemStacks() {
	}

	/** The stack for item {@code index} of the current item list. Main thread only. */
	public static ItemStack get(ItemDb db, int index) {
		Minecraft mc = Minecraft.getInstance();
		int version = ItemRepository.version();
		// The "missing" model object is replaced on every resource reload, e.g. when Hypixel's
		// resource pack loads; rebuilding then lets items pick up the pack's models.
		Object missing = mc.getModelManager().getItemModel(MISSING_MODEL);
		if (version != cacheVersion || mc.getConnection() != cacheConnection || cache.length != db.size()
				|| missing != cacheMissingModel) {
			cache = new ItemStack[db.size()];
			cacheVersion = version;
			cacheConnection = mc.getConnection(); // item data is bound per connection
			cacheMissingModel = missing;
			PLAIN.clear();
			FULL.clear();
			STACK64.clear();
		}
		ItemStack s = cache[index];
		if (s == null) {
			s = create(db.get(index));
			cache[index] = s;
		}
		return s;
	}

	/** A stack for any id: list items get their full look, others (vanilla) a plain item. */
	public static ItemStack forId(ItemDb db, String id, int count) {
		int index = db.indexOf(id);
		ItemStack base;
		if (index >= 0) {
			base = get(db, index);
		} else {
			ItemStack plain = PLAIN.get(id);
			if (plain != null) {
				return count == 1 ? plain : plain.copyWithCount(Math.min(count, 99));
			}
			// NEU writes vanilla variants as "INK_SACK-4"
			int dash = id.lastIndexOf('-');
			int damage = 0;
			String material = id;
			if (dash > 0) {
				try {
					damage = Integer.parseInt(id.substring(dash + 1));
					material = id.substring(0, dash);
				} catch (NumberFormatException ignored) {
					// not a damage suffix
				}
			}
			base = new ItemStack(item(LegacyMaterials.modernId(material, damage)));
			if (PLAIN.size() < 512) {
				PLAIN.put(id, base);
			}
		}
		return count == 1 ? base : base.copyWithCount(Math.min(count, 99));
	}

	/**
	 * The stack to show in a tooltip: the list item with its full in-game description when
	 * the NEU file is already downloaded, otherwise the basic stack. Never starts a download.
	 */
	public static ItemStack full(ItemDb db, String id) {
		ItemStack base = forId(db, id, 1); // also clears FULL when the caches are rebuilt
		ItemStack s = FULL.get(id);
		if (s != null) {
			return s;
		}
		if (db.indexOf(id) < 0) {
			return base;
		}
		ItemRepository.NeuResult neu = ItemRepository.peekNeu(id);
		if (neu == null || neu.status() != ItemRepository.Status.READY || neu.item().lore().isEmpty()) {
			return base;
		}
		s = base.copy();
		try {
			List<Component> lines = new ArrayList<>(neu.item().lore().size() + 1);
			for (String line : neu.item().lore()) {
				lines.add(legacy(PetCatalog.fill(id, line))); // pets: {STRENGTH} etc. at level 100
			}
			lines.add(Component.literal(id).withStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.DARK_GRAY)));
			s.set(DataComponents.LORE, new ItemLore(lines));
		} catch (Throwable t) {
			QuietLog.warnOnce("item-lore", "Could not build the description of " + id, t);
			s = base;
		}
		if (FULL.size() < 512) {
			FULL.put(id, s);
		}
		return s;
	}

	/** Bazaar items as a stack of 64 (one per id, rebuilt when the base stack changes). */
	private static final java.util.Map<String, ItemStack[]> STACK64 = new java.util.HashMap<>();
	private static int stack64Version = -1;

	/**
	 * For tooltips in the item list: items sold on the bazaar come as a stack of 64, so Item
	 * Prices shows "Hold Shift for ×64" and Shift gives the whole-stack price. Other items
	 * (gear, pets) stay a single item.
	 */
	public static ItemStack asStack(ItemStack single, String id) {
		int priceVersion = dev.senlxng.skyblockmod.price.PriceService.version();
		if (priceVersion != stack64Version) {
			STACK64.clear(); // new prices: an item may have become a bazaar item
			stack64Version = priceVersion;
		}
		ItemStack[] cached = STACK64.get(id);
		if (cached != null && cached[0] == single) {
			return cached[1];
		}
		dev.senlxng.skyblockmod.price.PriceKeys keys =
				dev.senlxng.skyblockmod.price.PriceKeys.build(id, null, null, -1, null, 0, null, 0);
		ItemStack out = keys.bazaar() == null ? single : Double.isNaN(dev.senlxng.skyblockmod.price.PriceService.bazaarBuy(keys.bazaar()))
				&& Double.isNaN(dev.senlxng.skyblockmod.price.PriceService.bazaarSell(keys.bazaar()))
				? single : single.copyWithCount(64);
		if (STACK64.size() > 512) {
			STACK64.clear();
		}
		STACK64.put(id, new ItemStack[] {single, out});
		return out;
	}

	/** "§6§lLEGENDARY" -> styled text. Lore isn't italic purple like vanilla's default. */
	public static Component legacy(String line) {
		var out = Component.empty().withStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GRAY));
		for (LegacyText.Run r : LegacyText.parse(line)) {
			Style st = Style.EMPTY.withBold(r.bold()).withItalic(r.italic()).withUnderlined(r.underlined())
					.withStrikethrough(r.strikethrough()).withObfuscated(r.obfuscated());
			if (r.color() >= 0) {
				st = st.withColor(r.color());
			}
			out.append(Component.literal(r.text()).withStyle(st));
		}
		return out;
	}

	private static Item item(String modernId) {
		Identifier key = Identifier.tryParse("minecraft:" + modernId);
		Item item = key == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(key);
		return item == Items.AIR ? Items.PAPER : item;
	}

	private static ItemStack create(SkyItem it) {
		ItemStack stack = new ItemStack(item(LegacyMaterials.modernId(it.material, it.durability)));
		try {
			stack.set(DataComponents.ITEM_NAME, Component.literal(it.name)
					.withStyle(Style.EMPTY.withColor(Rarity.color(it.tier) & 0xFFFFFF)));
			CompoundTag tag = new CompoundTag();
			tag.putString("id", it.id);
			stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
			stack.set(DataComponents.LORE, new ItemLore(lore(it)));
			// Hide vanilla attribute lines (e.g. "+6 Attack Damage" on an iron sword)
			LinkedHashSet<net.minecraft.core.component.DataComponentType<?>> hidden = new LinkedHashSet<>();
			hidden.add(DataComponents.ATTRIBUTE_MODIFIERS);
			hidden.add(DataComponents.DYED_COLOR);
			stack.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(false, hidden));
			// Hypixel's resource pack gives many items their own model (most are paper otherwise).
			// Only use it when that model is actually loaded, never show the purple "missing" cube.
			if (it.itemModel != null) {
				Identifier model = Identifier.tryParse(it.itemModel);
				var models = Minecraft.getInstance().getModelManager();
				if (model != null && models.getItemModel(model) != models.getItemModel(MISSING_MODEL)) {
					stack.set(DataComponents.ITEM_MODEL, model);
				}
			}
			if (it.glowing) {
				stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
			}
			if (it.color >= 0) {
				stack.set(DataComponents.DYED_COLOR, new DyedItemColor(it.color));
			}
			if (it.skin != null && stack.is(Items.PLAYER_HEAD)) {
				// The texture is downloaded by Minecraft only when the head is actually drawn
				UUID uuid = UUID.nameUUIDFromBytes(it.skin.getBytes(StandardCharsets.UTF_8));
				PropertyMap props = new PropertyMap(ImmutableMultimap.of("textures", new Property("textures", it.skin)));
				stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(new GameProfile(uuid, "", props)));
			}
			if (stack.is(Items.PLAYER_HEAD)) {
				// A head with a profile is named "<profile name>'s Head" by Minecraft, which wins
				// over ITEM_NAME (and our profile has no name: "'s Head"). A custom name wins over both.
				stack.set(DataComponents.CUSTOM_NAME, Component.literal(it.name)
						.withStyle(Style.EMPTY.withItalic(false).withColor(Rarity.color(it.tier) & 0xFFFFFF)));
			}
		} catch (Throwable t) {
			QuietLog.warnOnce("item-stack", "Could not fully build item " + it.id, t);
		}
		return stack;
	}

	private static List<Component> lore(SkyItem it) {
		List<Component> lines = new ArrayList<>(3);
		String rarity = it.rarityLine();
		if (!rarity.isEmpty()) {
			lines.add(Component.literal(rarity).withStyle(Style.EMPTY.withItalic(false).withBold(true)
					.withColor(Rarity.color(it.tier) & 0xFFFFFF)));
		}
		if (!Double.isNaN(it.npcSell)) {
			lines.add(Component.literal("NPC sell: ").withStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.GRAY))
					.append(Component.literal(PriceFormat.coins(it.npcSell, true)).withStyle(ChatFormatting.GOLD)));
		}
		lines.add(Component.literal(it.id).withStyle(Style.EMPTY.withItalic(false).withColor(ChatFormatting.DARK_GRAY)));
		return lines;
	}
}

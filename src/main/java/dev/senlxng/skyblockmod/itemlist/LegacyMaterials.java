package dev.senlxng.skyblockmod.itemlist;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Hypixel's item data still uses Minecraft 1.8 (Bukkit) material names plus a damage value,
 * e.g. {@code SKULL_ITEM:3} or {@code INK_SACK:4}. This turns them into modern item ids
 * ("player_head", "lapis_lazuli"). Pure Java; anything unknown falls back to the lowercase
 * name, and the caller uses paper if even that doesn't exist.
 */
public final class LegacyMaterials {
	/** 1.8 colour order used by wool, carpet, glass, clay (damage 0..15). */
	private static final String[] COLORS = {
			"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
			"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
	/** INK_SACK damage 0..15. */
	private static final String[] DYES = {
			"ink_sac", "red_dye", "green_dye", "cocoa_beans", "lapis_lazuli", "purple_dye", "cyan_dye",
			"light_gray_dye", "gray_dye", "pink_dye", "lime_dye", "yellow_dye", "light_blue_dye",
			"magenta_dye", "orange_dye", "bone_meal"};
	private static final String[] WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak"};

	/** Materials whose damage picks one of several items. */
	private static final Map<String, String[]> VARIANTS = new HashMap<>();
	/** Plain renames. */
	private static final Map<String, String> RENAMES = new HashMap<>();

	static {
		VARIANTS.put("SKULL_ITEM", new String[]{"skeleton_skull", "wither_skeleton_skull", "zombie_head",
				"player_head", "creeper_head", "dragon_head"});
		VARIANTS.put("LOG", new String[]{"oak_log", "spruce_log", "birch_log", "jungle_log"});
		VARIANTS.put("LOG_2", new String[]{"acacia_log", "dark_oak_log"});
		VARIANTS.put("LEAVES", new String[]{"oak_leaves", "spruce_leaves", "birch_leaves", "jungle_leaves"});
		VARIANTS.put("LEAVES_2", new String[]{"acacia_leaves", "dark_oak_leaves"});
		VARIANTS.put("STONE", new String[]{"stone", "granite", "polished_granite", "diorite",
				"polished_diorite", "andesite", "polished_andesite"});
		VARIANTS.put("DIRT", new String[]{"dirt", "coarse_dirt", "podzol"});
		VARIANTS.put("SAND", new String[]{"sand", "red_sand"});
		VARIANTS.put("SANDSTONE", new String[]{"sandstone", "chiseled_sandstone", "cut_sandstone"});
		VARIANTS.put("RED_SANDSTONE", new String[]{"red_sandstone", "chiseled_red_sandstone", "cut_red_sandstone"});
		VARIANTS.put("SMOOTH_BRICK", new String[]{"stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks",
				"chiseled_stone_bricks"});
		VARIANTS.put("PRISMARINE", new String[]{"prismarine", "prismarine_bricks", "dark_prismarine"});
		VARIANTS.put("SPONGE", new String[]{"sponge", "wet_sponge"});
		VARIANTS.put("QUARTZ_BLOCK", new String[]{"quartz_block", "chiseled_quartz_block", "quartz_pillar"});
		VARIANTS.put("STEP", new String[]{"smooth_stone_slab", "sandstone_slab", "oak_slab", "cobblestone_slab",
				"brick_slab", "stone_brick_slab", "nether_brick_slab", "quartz_slab"});
		VARIANTS.put("RED_ROSE", new String[]{"poppy", "blue_orchid", "allium", "azure_bluet", "red_tulip",
				"orange_tulip", "white_tulip", "pink_tulip", "oxeye_daisy"});
		VARIANTS.put("DOUBLE_PLANT", new String[]{"sunflower", "lilac", "tall_grass", "large_fern", "rose_bush", "peony"});
		VARIANTS.put("LONG_GRASS", new String[]{"dead_bush", "short_grass", "fern"});
		VARIANTS.put("RAW_FISH", new String[]{"cod", "salmon", "tropical_fish", "pufferfish"});
		VARIANTS.put("COOKED_FISH", new String[]{"cooked_cod", "cooked_salmon"});
		VARIANTS.put("COAL", new String[]{"coal", "charcoal"});
		VARIANTS.put("GOLDEN_APPLE", new String[]{"golden_apple", "enchanted_golden_apple"});
		VARIANTS.put("INK_SACK", DYES);
		String[] planks = new String[6];
		String[] saplings = new String[6];
		String[] slabs = new String[6];
		for (int i = 0; i < 6; i++) {
			planks[i] = WOODS[i] + "_planks";
			saplings[i] = WOODS[i] + "_sapling";
			slabs[i] = WOODS[i] + "_slab";
		}
		VARIANTS.put("WOOD", planks);
		VARIANTS.put("SAPLING", saplings);
		VARIANTS.put("WOOD_STEP", slabs);

		String[][] renames = {
				{"ACACIA_DOOR_ITEM", "acacia_door"}, {"BIRCH_DOOR_ITEM", "birch_door"},
				{"DARK_OAK_DOOR_ITEM", "dark_oak_door"}, {"JUNGLE_DOOR_ITEM", "jungle_door"},
				{"SPRUCE_DOOR_ITEM", "spruce_door"}, {"WOOD_DOOR", "oak_door"},
				{"FENCE", "oak_fence"}, {"FENCE_GATE", "oak_fence_gate"}, {"NETHER_FENCE", "nether_brick_fence"},
				{"IRON_FENCE", "iron_bars"}, {"THIN_GLASS", "glass_pane"},
				{"BIRCH_WOOD_STAIRS", "birch_stairs"}, {"JUNGLE_WOOD_STAIRS", "jungle_stairs"},
				{"SPRUCE_WOOD_STAIRS", "spruce_stairs"}, {"WOOD_STAIRS", "oak_stairs"},
				{"SMOOTH_STAIRS", "stone_brick_stairs"}, {"COBBLE_WALL", "cobblestone_wall"},
				{"BED", "red_bed"}, {"BOAT", "oak_boat"}, {"BOOK_AND_QUILL", "writable_book"},
				{"BREWING_STAND_ITEM", "brewing_stand"}, {"CAULDRON_ITEM", "cauldron"},
				{"FLOWER_POT_ITEM", "flower_pot"}, {"CARROT_ITEM", "carrot"}, {"POTATO_ITEM", "potato"},
				{"CARROT_STICK", "carrot_on_a_stick"}, {"CLAY_BRICK", "brick"}, {"BRICK", "bricks"},
				{"COMMAND", "command_block"}, {"DIODE", "repeater"}, {"REDSTONE_COMPARATOR", "comparator"},
				{"REDSTONE_LAMP_OFF", "redstone_lamp"}, {"REDSTONE_TORCH_ON", "redstone_torch"},
				{"DIAMOND_BARDING", "diamond_horse_armor"}, {"GOLD_BARDING", "golden_horse_armor"},
				{"IRON_BARDING", "iron_horse_armor"}, {"ENCHANTMENT_TABLE", "enchanting_table"},
				{"ENDER_PORTAL_FRAME", "end_portal_frame"}, {"ENDER_STONE", "end_stone"},
				{"EXPLOSIVE_MINECART", "tnt_minecart"}, {"POWERED_MINECART", "furnace_minecart"},
				{"STORAGE_MINECART", "chest_minecart"}, {"EXP_BOTTLE", "experience_bottle"},
				{"EYE_OF_ENDER", "ender_eye"}, {"EMPTY_MAP", "map"}, {"MAP", "filled_map"},
				{"FIREWORK", "firework_rocket"}, {"FIREWORK_CHARGE", "firework_star"},
				{"GOLD_AXE", "golden_axe"}, {"GOLD_BOOTS", "golden_boots"}, {"GOLD_CHESTPLATE", "golden_chestplate"},
				{"GOLD_HELMET", "golden_helmet"}, {"GOLD_HOE", "golden_hoe"}, {"GOLD_LEGGINGS", "golden_leggings"},
				{"GOLD_PICKAXE", "golden_pickaxe"}, {"GOLD_SPADE", "golden_shovel"}, {"GOLD_SWORD", "golden_sword"},
				{"GOLD_PLATE", "light_weighted_pressure_plate"}, {"IRON_PLATE", "heavy_weighted_pressure_plate"},
				{"STONE_PLATE", "stone_pressure_plate"}, {"WOOD_PLATE", "oak_pressure_plate"},
				{"WOOD_BUTTON", "oak_button"},
				{"DIAMOND_SPADE", "diamond_shovel"}, {"IRON_SPADE", "iron_shovel"}, {"STONE_SPADE", "stone_shovel"},
				{"WOOD_SPADE", "wooden_shovel"}, {"WOOD_AXE", "wooden_axe"}, {"WOOD_HOE", "wooden_hoe"},
				{"WOOD_PICKAXE", "wooden_pickaxe"}, {"WOOD_SWORD", "wooden_sword"},
				{"GOLD_RECORD", "music_disc_13"}, {"GREEN_RECORD", "music_disc_cat"},
				{"RECORD_3", "music_disc_blocks"}, {"RECORD_4", "music_disc_chirp"}, {"RECORD_5", "music_disc_far"},
				{"RECORD_6", "music_disc_mall"}, {"RECORD_7", "music_disc_mellohi"}, {"RECORD_8", "music_disc_stal"},
				{"RECORD_9", "music_disc_strad"}, {"RECORD_10", "music_disc_ward"}, {"RECORD_11", "music_disc_11"},
				{"RECORD_12", "music_disc_wait"},
				{"GRASS", "grass_block"}, {"GRILLED_PORK", "cooked_porkchop"}, {"PORK", "porkchop"},
				{"HARD_CLAY", "terracotta"}, {"HUGE_MUSHROOM_1", "brown_mushroom_block"},
				{"HUGE_MUSHROOM_2", "red_mushroom_block"}, {"LEASH", "lead"}, {"MELON", "melon_slice"},
				{"MELON_BLOCK", "melon"}, {"MOB_SPAWNER", "spawner"}, {"MONSTER_EGG", "pig_spawn_egg"},
				{"MUSHROOM_SOUP", "mushroom_stew"}, {"MYCEL", "mycelium"}, {"NETHER_BRICK", "nether_bricks"},
				{"NETHER_BRICK_ITEM", "nether_brick"}, {"NETHER_STALK", "nether_wart"},
				{"PISTON_BASE", "piston"}, {"PISTON_STICKY_BASE", "sticky_piston"},
				{"QUARTZ_ORE", "nether_quartz_ore"}, {"RAILS", "rail"}, {"RAW_BEEF", "beef"},
				{"RAW_CHICKEN", "chicken"}, {"SEEDS", "wheat_seeds"}, {"SIGN", "oak_sign"},
				{"SNOW_BALL", "snowball"}, {"SPECKLED_MELON", "glistering_melon_slice"}, {"SULPHUR", "gunpowder"},
				{"TRAP_DOOR", "oak_trapdoor"}, {"WATCH", "clock"}, {"WATER_LILY", "lily_pad"}, {"WEB", "cobweb"},
				{"WORKBENCH", "crafting_table"}, {"YELLOW_FLOWER", "dandelion"}, {"POTION", "potion"},
		};
		for (String[] r : renames) {
			RENAMES.put(r[0], r[1]);
		}
	}

	private LegacyMaterials() {
	}

	/** Modern item id (without "minecraft:") for a 1.8 material name and damage value. */
	public static String modernId(String material, int damage) {
		if (material == null || material.isEmpty()) {
			return "paper";
		}
		String m = material.toUpperCase(Locale.ROOT);
		int colour = damage >= 0 && damage < 16 ? damage : 0;
		switch (m) {
			case "WOOL":
				return COLORS[colour] + "_wool";
			case "CARPET":
				return COLORS[colour] + "_carpet";
			case "STAINED_CLAY":
				return COLORS[colour] + "_terracotta";
			case "STAINED_GLASS":
				return COLORS[colour] + "_stained_glass";
			case "STAINED_GLASS_PANE":
				return COLORS[colour] + "_stained_glass_pane";
			case "BANNER":
				return COLORS[15 - colour] + "_banner"; // banners count colours the other way round
			default:
				break;
		}
		String[] variants = VARIANTS.get(m);
		if (variants != null) {
			return damage >= 0 && damage < variants.length ? variants[damage] : variants[0];
		}
		String renamed = RENAMES.get(m);
		return renamed != null ? renamed : m.toLowerCase(Locale.ROOT);
	}
}

package de.hugoutils.logic;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Built-in vanilla recipes. Since 1.21.2 the server no longer sends all recipes to the client,
 * so the mod ships its own table. Ids without namespace, "#name" stands for a group of items.
 */
public final class RecipeBook {
    public record Recipe(int output, Map<String, Integer> ingredients) {
    }

    private static final Map<String, Recipe> RECIPES = new LinkedHashMap<>();
    private static final List<String> WOODS = List.of("oak", "spruce", "birch", "jungle", "acacia",
            "dark_oak", "mangrove", "cherry", "pale_oak", "crimson", "warped");
    private static final List<String> COLORS = List.of("white", "orange", "magenta", "light_blue",
            "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown",
            "green", "red", "black");
    private static final Set<String> STONE_MATERIALS =
            Set.of("cobblestone", "cobbled_deepslate", "blackstone");

    private RecipeBook() {
    }

    public static Recipe get(String id) {
        return RECIPES.get(id);
    }

    public static Set<String> ids() {
        return Collections.unmodifiableSet(RECIPES.keySet());
    }

    public static boolean matchesTag(String tag, String item) {
        return switch (tag) {
            case "#planks" -> item.endsWith("_planks");
            case "#logs" -> !item.equals("mushroom_stem") && (item.endsWith("_log")
                    || item.endsWith("_wood") || item.endsWith("_stem") || item.endsWith("_hyphae"));
            case "#wooden_slabs" -> item.endsWith("_slab")
                    && (WOODS.contains(item.substring(0, item.length() - 5)) || item.equals("bamboo_slab"));
            case "#stone_materials" -> STONE_MATERIALS.contains(item);
            case "#coals" -> item.equals("coal") || item.equals("charcoal");
            default -> false;
        };
    }

    /** Adds a recipe; ingredients are given as "id", count, "id", count ... */
    private static void add(String id, int output, Object... parts) {
        Map<String, Integer> ingredients = new LinkedHashMap<>();
        for (int i = 0; i < parts.length; i += 2) {
            ingredients.put((String) parts[i], (Integer) parts[i + 1]);
        }
        RECIPES.put(id, new Recipe(output, ingredients));
    }

    static {
        add("#planks", 4, "#logs", 1);
        add("#wooden_slabs", 6, "#planks", 3);
        for (String wood : WOODS) {
            boolean nether = wood.equals("crimson") || wood.equals("warped");
            String planks = wood + "_planks";
            add(planks, 4, wood + (nether ? "_stem" : "_log"), 1);
            add(wood + "_slab", 6, planks, 3);
            add(wood + "_stairs", 4, planks, 6);
            add(wood + "_fence", 3, planks, 4, "stick", 2);
            add(wood + "_fence_gate", 1, planks, 2, "stick", 4);
            add(wood + "_door", 3, planks, 6);
            add(wood + "_trapdoor", 2, planks, 6);
            add(wood + "_button", 1, planks, 1);
            add(wood + "_pressure_plate", 1, planks, 2);
            add(wood + "_sign", 3, planks, 6, "stick", 1);
            if (!nether) {
                add(wood + "_boat", 1, planks, 5);
            }
        }
        add("stick", 4, "#planks", 2);
        add("crafting_table", 1, "#planks", 4);
        add("chest", 1, "#planks", 8);
        add("barrel", 1, "#planks", 6, "#wooden_slabs", 2);
        add("bowl", 4, "#planks", 3);
        add("ladder", 3, "stick", 7);

        // Tools, weapons, armor
        String[][] toolMaterials = {{"wooden", "#planks"}, {"stone", "#stone_materials"},
                {"iron", "iron_ingot"}, {"golden", "gold_ingot"}, {"diamond", "diamond"}};
        for (String[] m : toolMaterials) {
            add(m[0] + "_pickaxe", 1, m[1], 3, "stick", 2);
            add(m[0] + "_axe", 1, m[1], 3, "stick", 2);
            add(m[0] + "_shovel", 1, m[1], 1, "stick", 2);
            add(m[0] + "_hoe", 1, m[1], 2, "stick", 2);
            add(m[0] + "_sword", 1, m[1], 2, "stick", 1);
        }
        String[][] armorMaterials = {{"leather", "leather"}, {"iron", "iron_ingot"},
                {"golden", "gold_ingot"}, {"diamond", "diamond"}};
        for (String[] m : armorMaterials) {
            add(m[0] + "_helmet", 1, m[1], 5);
            add(m[0] + "_chestplate", 1, m[1], 8);
            add(m[0] + "_leggings", 1, m[1], 7);
            add(m[0] + "_boots", 1, m[1], 4);
        }
        for (String piece : List.of("pickaxe", "axe", "shovel", "hoe", "sword",
                "helmet", "chestplate", "leggings", "boots")) {
            add("netherite_" + piece, 1, "netherite_upgrade_smithing_template", 1,
                    "diamond_" + piece, 1, "netherite_ingot", 1);
        }
        add("netherite_ingot", 1, "netherite_scrap", 4, "gold_ingot", 4);
        add("bow", 1, "stick", 3, "string", 3);
        add("crossbow", 1, "stick", 3, "string", 2, "iron_ingot", 1, "tripwire_hook", 1);
        add("arrow", 4, "flint", 1, "stick", 1, "feather", 1);
        add("shield", 1, "#planks", 6, "iron_ingot", 1);
        add("fishing_rod", 1, "stick", 3, "string", 2);
        add("flint_and_steel", 1, "iron_ingot", 1, "flint", 1);
        add("shears", 1, "iron_ingot", 2);
        add("bucket", 1, "iron_ingot", 3);
        add("compass", 1, "iron_ingot", 4, "redstone", 1);
        add("clock", 1, "gold_ingot", 4, "redstone", 1);
        add("spyglass", 1, "copper_ingot", 2, "amethyst_shard", 1);
        add("brush", 1, "feather", 1, "copper_ingot", 1, "stick", 1);

        // Storage blocks and small items
        add("iron_block", 1, "iron_ingot", 9);
        add("gold_block", 1, "gold_ingot", 9);
        add("diamond_block", 1, "diamond", 9);
        add("emerald_block", 1, "emerald", 9);
        add("lapis_block", 1, "lapis_lazuli", 9);
        add("redstone_block", 1, "redstone", 9);
        add("coal_block", 1, "coal", 9);
        add("copper_block", 1, "copper_ingot", 9);
        add("netherite_block", 1, "netherite_ingot", 9);
        add("hay_block", 1, "wheat", 9);
        add("slime_block", 1, "slime_ball", 9);
        add("honey_block", 1, "honey_bottle", 4);
        add("bone_meal", 3, "bone", 1);
        add("bone_block", 1, "bone_meal", 9);
        add("melon", 1, "melon_slice", 9);
        add("dried_kelp_block", 1, "dried_kelp", 9);
        add("quartz_block", 1, "quartz", 4);
        add("bricks", 1, "brick", 4);
        add("nether_bricks", 1, "nether_brick", 4);
        add("sandstone", 1, "sand", 4);
        add("glowstone", 1, "glowstone_dust", 4);
        add("white_wool", 1, "string", 4);
        add("iron_nugget", 9, "iron_ingot", 1);
        add("gold_nugget", 9, "gold_ingot", 1);

        // Smelted
        add("stone", 1, "cobblestone", 1);
        add("smooth_stone", 1, "stone", 1);
        add("glass", 1, "sand", 1);

        // Building
        add("stone_bricks", 4, "stone", 4);
        add("stone_slab", 6, "stone", 3);
        add("smooth_stone_slab", 6, "smooth_stone", 3);
        add("glass_pane", 16, "glass", 6);
        add("iron_bars", 16, "iron_ingot", 6);
        add("iron_door", 3, "iron_ingot", 6);
        add("iron_trapdoor", 1, "iron_ingot", 4);
        add("chain", 1, "iron_ingot", 1, "iron_nugget", 2);
        add("torch", 4, "#coals", 1, "stick", 1);
        add("soul_torch", 4, "#coals", 1, "stick", 1, "soul_sand", 1);
        add("lantern", 1, "iron_nugget", 8, "torch", 1);
        add("campfire", 1, "stick", 3, "#coals", 1, "#logs", 3);
        add("scaffolding", 6, "bamboo", 6, "string", 1);
        add("furnace", 1, "#stone_materials", 8);
        add("blast_furnace", 1, "iron_ingot", 5, "furnace", 1, "smooth_stone", 3);
        add("smoker", 1, "#logs", 4, "furnace", 1);
        add("anvil", 1, "iron_block", 3, "iron_ingot", 4);
        add("cauldron", 1, "iron_ingot", 7);
        add("composter", 1, "#wooden_slabs", 7);
        add("loom", 1, "#planks", 2, "string", 2);
        add("cartography_table", 1, "#planks", 4, "paper", 2);
        add("fletching_table", 1, "#planks", 4, "flint", 2);
        add("smithing_table", 1, "#planks", 4, "iron_ingot", 2);
        add("stonecutter", 1, "stone", 3, "iron_ingot", 1);
        add("grindstone", 1, "stick", 2, "stone_slab", 1, "#planks", 2);
        add("paper", 3, "sugar_cane", 3);
        add("book", 1, "paper", 3, "leather", 1);
        add("bookshelf", 1, "#planks", 6, "book", 3);
        add("lectern", 1, "#wooden_slabs", 4, "bookshelf", 1);
        add("enchanting_table", 1, "book", 1, "diamond", 2, "obsidian", 4);
        add("brewing_stand", 1, "blaze_rod", 1, "#stone_materials", 3);
        add("blaze_powder", 2, "blaze_rod", 1);
        add("ender_eye", 1, "ender_pearl", 1, "blaze_powder", 1);
        add("ender_chest", 1, "obsidian", 8, "ender_eye", 1);
        add("shulker_box", 1, "shulker_shell", 2, "chest", 1);
        add("beacon", 1, "glass", 5, "obsidian", 3, "nether_star", 1);
        add("respawn_anchor", 1, "crying_obsidian", 6, "glowstone", 3);
        add("end_crystal", 1, "glass", 7, "ender_eye", 1, "ghast_tear", 1);
        add("item_frame", 1, "stick", 8, "leather", 1);
        add("armor_stand", 1, "stick", 6, "smooth_stone_slab", 1);
        for (String color : COLORS) {
            add(color + "_bed", 1, color + "_wool", 3, "#planks", 3);
        }

        // Redstone and transport
        add("lever", 1, "cobblestone", 1, "stick", 1);
        add("stone_button", 1, "stone", 1);
        add("stone_pressure_plate", 1, "stone", 2);
        add("light_weighted_pressure_plate", 1, "gold_ingot", 2);
        add("heavy_weighted_pressure_plate", 1, "iron_ingot", 2);
        add("tripwire_hook", 2, "iron_ingot", 1, "stick", 1, "#planks", 1);
        add("redstone_torch", 1, "redstone", 1, "stick", 1);
        add("repeater", 1, "stone", 3, "redstone_torch", 2, "redstone", 1);
        add("comparator", 1, "stone", 3, "redstone_torch", 3, "quartz", 1);
        add("piston", 1, "#planks", 3, "cobblestone", 4, "iron_ingot", 1, "redstone", 1);
        add("sticky_piston", 1, "piston", 1, "slime_ball", 1);
        add("observer", 1, "cobblestone", 6, "redstone", 2, "quartz", 1);
        add("dropper", 1, "cobblestone", 7, "redstone", 1);
        add("dispenser", 1, "cobblestone", 7, "bow", 1, "redstone", 1);
        add("hopper", 1, "iron_ingot", 5, "chest", 1);
        add("note_block", 1, "#planks", 8, "redstone", 1);
        add("jukebox", 1, "#planks", 8, "diamond", 1);
        add("redstone_lamp", 1, "redstone", 4, "glowstone", 1);
        add("target", 1, "redstone", 4, "hay_block", 1);
        add("daylight_detector", 1, "glass", 3, "quartz", 3, "#wooden_slabs", 3);
        add("tnt", 1, "gunpowder", 5, "sand", 4);
        add("rail", 16, "iron_ingot", 6, "stick", 1);
        add("powered_rail", 6, "gold_ingot", 6, "stick", 1, "redstone", 1);
        add("detector_rail", 6, "iron_ingot", 6, "stone_pressure_plate", 1, "redstone", 1);
        add("activator_rail", 6, "iron_ingot", 6, "stick", 2, "redstone_torch", 1);
        add("minecart", 1, "iron_ingot", 5);
        add("chest_minecart", 1, "minecart", 1, "chest", 1);
        add("hopper_minecart", 1, "minecart", 1, "hopper", 1);

        // Food and misc
        add("golden_apple", 1, "gold_ingot", 8, "apple", 1);
        add("golden_carrot", 1, "gold_nugget", 8, "carrot", 1);
        add("bread", 1, "wheat", 3);
        add("sugar", 1, "sugar_cane", 1);
        add("cookie", 8, "wheat", 2, "cocoa_beans", 1);
        add("cake", 1, "milk_bucket", 3, "sugar", 2, "egg", 1, "wheat", 3);
        add("firework_rocket", 3, "paper", 1, "gunpowder", 1);
        add("lead", 2, "string", 4, "slime_ball", 1);
    }
}

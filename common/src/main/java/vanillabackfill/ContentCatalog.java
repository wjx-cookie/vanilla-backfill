package vanillabackfill;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Stage 4 catalogue: the 115 user-visible units tagged by the kind of content
 * they land as. This is the acceptance scope, not a registry of block ids:
 * each unit registers its concrete ids when its implementation lands.
 *
 * coverage() is deliberately strict: a unit with no category is a defect.
 */
public final class ContentCatalog {

    public enum Category { BLOCK, ITEM, ENTITY, WORLDGEN, DATA, SUPPORT, CLIENT }

    public record Info(String unit, Category category, String primaryBehaviour) {}

    private static final Map<String, Info> INFO = new LinkedHashMap<>();

    private ContentCatalog() {}

    private static void tag(Category category, String behaviour, String... units) {
        for (String unit : units) {
            INFO.putIfAbsent(unit, new Info(unit, category, behaviour));
        }
    }

    static {
        tag(Category.BLOCK, "方块状态、形状与交互",
                "eyeblossom", "resin_blocks", "creaking_heart", "pale_moss_blocks",
                "bush", "cactus_flower", "firefly_bush", "leaf_litter", "wildflowers",
                "short_dry_grass", "tall_dry_grass", "fallen_trees", "test_block",
                "test_instance_block", "dried_ghast", "copper_chest", "copper_golem_statue",
                "weathering_copper_blocks", "shelf", "sulfur_block_set", "cinnabar_block_set",
                "potent_sulfur", "sulfur_spike", "shelf_mushroom", "red_shrub", "cushion",
                "straw_bed", "wool_stairs_slabs", "concrete_stairs_slabs", "speleothem",
                "poplar_set", "ice_crystal", "icicle", "brittle_ice", "packed_ice_bricks",
                "snow_bricks", "calcite_set", "chiseled_soulshale", "jukebox_playlist");
        tag(Category.ITEM, "物品、组件与配方",
                "bundle", "banner_pattern_field_masoned", "banner_pattern_bordure_indented",
                "item_rarity_rebalance", "item_components_1_21_2", "pale_oak_boats",
                "resin_armor_trim", "copper_tools", "copper_armor", "copper_nugget",
                "copper_horse_armor", "spear", "nautilus_armor", "netherite_horse_armor",
                "breath_of_the_nautilus", "spear_loot_tables", "golden_dandelion",
                "name_tag_recipe", "saddle_recipe", "music_disc_tears", "music_disc_bounce",
                "music_disc_flurry", "sulfur_cube_bucket", "freezing_potions",
                "note_block_trumpet", "ghast_harness", "block_transformer", "leash_knot_break_sound");
        tag(Category.ENTITY, "实体、属性与 AI",
                "salmon_size_variants", "baby_aquatic_mobs", "pale_oak_set", "creaking",
                "creaking_spawn_egg", "cold_warm_mob_variants", "blue_egg", "brown_egg",
                "sheep_biome_tinting", "wolf_sound_variants", "ghastling", "happy_ghast",
                "copper_golem", "nautilus", "zombie_nautilus", "parched", "camel_husk",
                "zombie_horse_spawn", "zombie_horseman", "baby_mob_models", "rabbit_model",
                "baby_equipment_render", "animal_sound_variants", "sulfur_cube",
                "sulfur_cube_spawn_egg", "frostbite", "ice_ball", "freezing",
                "cold_sulfur_cube");
        tag(Category.WORLDGEN, "地物、群系与结构",
                "pale_garden", "poplar_trees", "sulphur_caves", "sulfur_spring",
                "dappled_forest", "abandoned_camp", "explorer_maps", "ice_caves",
                "falling_leaf_particles", "poplar_leaf_particles", "biome_ambient_sounds",
                "advancement_heart_transplanter", "advancement_stay_hydrated", "advancement_uh_oh");
        tag(Category.CLIENT, "HUD、模型与表现",
                "locator_bar", "posteffect", "compute_command");
        tag(Category.SUPPORT, "命令、规则与环境属性",
                "environment_attributes", "data_format_26_4", "jukebox_playlist");
        tag(Category.DATA, "数据注册项与格式",
                "item_components_1_21_2", "spear_loot_tables", "freezing_potions");
    }

    public static Set<String> units() {
        return VanillaIds.UNITS;
    }

    public static Info info(String unit) {
        return INFO.get(unit);
    }

    public static Set<String> unclassified() {
        Set<String> out = new LinkedHashSet<>(VanillaIds.UNITS);
        out.removeAll(INFO.keySet());
        return out;
    }

    public static Set<String> unknown() {
        Set<String> out = new LinkedHashSet<>(INFO.keySet());
        out.removeAll(VanillaIds.UNITS);
        return out;
    }

    public static int count() {
        return INFO.size();
    }

    public static Map<Category, List<String>> byCategory() {
        Map<Category, List<String>> out = new LinkedHashMap<>();
        for (Category category : Category.values()) {
            out.put(category, INFO.values().stream()
                    .filter(i -> i.category() == category)
                    .map(Info::unit)
                    .toList());
        }
        return out;
    }

    /** True only when the acceptance scope has no hole and no extra entry. */
    public static boolean coverage() {
        return unclassified().isEmpty() && unknown().isEmpty();
    }
}

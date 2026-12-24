package vanillabackfill.content.worldgen;

import java.util.List;

/** Card sulfur_spring: 26.4 ships ten exact structure templates under
 *  data/minecraft/structure/spring/sulfur_spring_*.nbt and three worldgen
 *  definitions (worldgen/feature/sulfur_spring.json,
 *  worldgen/feature/rooted_sulfur_spring.json,
 *  worldgen/placed_feature/rooted_sulfur_spring.json).
 *  1.21.1 HAS the native structure-template channel (StructureTemplateManager
 *  reads data/minecraft/structure/**), so the ten NBTs are injected verbatim
 *  as live data. The 26.4 "worldgen/feature/" channel and root_system config
 *  have no 1.21.1 reader; their exact ids and constants are pinned here and
 *  in verify_backfill.py's 5o axis, not silently rewritten as
 *  configured_feature equivalents. */
public final class SulfurSpringFeatures {
    private SulfurSpringFeatures() {}

    public static final List<String> STRUCTURE_IDS = List.of(
        "spring/sulfur_spring_extra_large_1", "spring/sulfur_spring_large_1",
        "spring/sulfur_spring_large_2", "spring/sulfur_spring_medium_1",
        "spring/sulfur_spring_medium_2", "spring/sulfur_spring_medium_3",
        "spring/sulfur_spring_small_1", "spring/sulfur_spring_small_2",
        "spring/sulfur_spring_small_3", "spring/sulfur_spring_small_4");

    /** Exact 26.4 worldgen ids (26.4-only channel). */
    public static final List<String> FEATURE_IDS = List.of(
        "sulfur_spring", "rooted_sulfur_spring");
    public static final String PLACED_FEATURE_ID = "rooted_sulfur_spring";

    /** Exact 26.4 rooted_sulfur_spring.json constants. */
    public static final int ALLOWED_VERTICAL_WATER_FOR_TREE = 1;
    public static final int HANGING_ROOT_PLACEMENT_ATTEMPTS = 1;
    public static final int HANGING_ROOT_RADIUS = 1;
    public static final int HANGING_ROOTS_VERTICAL_SPAN = 1;
    public static final int LEVEL_TEST_DISTANCE = 8;
    public static final int MAX_LEVEL_DEVIATION = 2;
    public static final int REQUIRED_VERTICAL_SPACE_FOR_TREE = 5;
    public static final int ROOT_COLUMN_MAX_HEIGHT = 184;
    public static final int ROOT_PLACEMENT_ATTEMPTS = 20;
    public static final int ROOT_RADIUS = 3;
    public static final String ROOT_REPLACEABLE = "#minecraft:azalea_root_replaceable";
    public static final String ROOT_STATE_PROVIDER = "minecraft:sulfur";
}

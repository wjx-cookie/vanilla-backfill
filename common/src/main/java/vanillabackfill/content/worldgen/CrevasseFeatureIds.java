package vanillabackfill.content.worldgen;

import java.util.List;

/** Card speleothem (large-cave speleothem feature group): 26.4
 *  CrevasseFeature.java / LargeSpeleothemFeature.java /
 *  SpeleothemFeature.java / SpeleothemClusterFeature.java / SpeleothemUtils.java
 *  and the exact data files
 *  data/minecraft/worldgen/feature/ice_crevasse.json,
 *  data/minecraft/worldgen/placed_feature/ice_crevasse.json,
 *  data/minecraft/tags/block/ice_crevasse_replaceables.json,
 *  data/minecraft/tags/block/speleothems.json (already landed by the icicle
 *  / sulfur_spike cards).
 *  1.21.1 HAS BlockState TIP_DIRECTION/THICKNESS/WATERLOGGED carriers (the
 *  landed SpeleothemBlock), the tags/block and Feature registries; the 26.4
 *  "worldgen/feature/" channel and the crevasse feature type have no 1.21.1
 *  reader, so only the tag is injected and the exact configuration values
 *  are pinned here rather than fabricated as self-invented equivalents. */
public final class CrevasseFeatureIds {
    private CrevasseFeatureIds() {}

    public static final List<String> FEATURE_IDS = List.of(
        "ice_crevasse", "large_speleothem", "speleothem",
        "speleothem_cluster", "crevasse");
    public static final String TAG_ID = "ice_crevasse_replaceables";

    /** Exact 26.4 ice_crevasse.json configuration values. */
    public static final int CARVE_DEPTH_MIN = 6;
    public static final int CARVE_DEPTH_MAX = 10;
    public static final int COLUMN_SURFACE_SEARCH_RANGE = 8;
    public static final int CURSOR_SURFACE_SEARCH_RANGE = 8;
    public static final int FILL_DEPTH_MIN = 4;
    public static final int FILL_DEPTH_MAX = 6;
    public static final int MAX_LENGTH = 16;
    public static final int MAX_WIDTH = 4;
    public static final int MIN_FOOTPRINT = 10;
    public static final float TAPERING = 0.6F;
    public static final float TURN_FACTOR = 0.05F;
    public static final float TWISTINESS = 4.0F;
    public static final int MAX_STEP_HEIGHT_DIFFERENCE = 1;

    /** Exact 26.4 speleothem card constants (SpeleothemBlock / Utils). */
    public static final int FALL_DELAY = 2;
    public static final float TRIDENT_BREAK_MIN_SPEED = 0.6F;
    public static final float DAMAGE_PER_SIZE_PER_BLOCK = 1.0F;
    public static final int MAX_DAMAGE = 40;
    public static final int DAMAGE_MAX_HEIGHT = 6;
    public static final float AVERAGE_GROWTH_DAYS = 5.0F;
    public static final double GROWTH_CHANCE = 0.011377778D;
    public static final int MAX_GROWTH_LENGTH = 7;
    public static final int STALAGMITE_SEARCH_RANGE = 10;
    public static final double TRUNCATION_CONSTANT = 0.384D;
    public static final double CIRCLE_SAMPLE_ARC_LENGTH = 6.0D;
}

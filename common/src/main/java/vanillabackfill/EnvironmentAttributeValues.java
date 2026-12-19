package vanillabackfill;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 26.4 environment-attribute defaults, transcribed value by value from the
 * extracted logic. This is the data layer only: on 1.21.1 these names do not
 * exist as a registry, so each value is served to the existing layer that
 * owns the same surface (BiomeSpecialEffects, DimensionType, weather checks).
 *
 * Nothing here writes into a vanilla biome or registry. The vanilla A keeps
 * its own values; the backport B is read only for content this mod adds.
 */
public final class EnvironmentAttributeValues {

    public enum Kind { FLOAT, INT, COLOR, BOOL, TEXT, LIST }

    public record Value(String name, String group, Kind kind, String raw) {}

    private static final Map<String, Value> VALUES = new LinkedHashMap<>();

    private EnvironmentAttributeValues() {}

    private static void add(String name, String group, Kind kind, String raw) {
        VALUES.put(name, new Value(name, group, kind, raw));
    }

    static {
        // visual (25)
        add("fog_color", "visual", Kind.COLOR, "0");
        add("fog_start_distance", "visual", Kind.FLOAT, "0.0");
        add("fog_end_distance", "visual", Kind.FLOAT, "1024.0");
        add("sky_fog_end_distance", "visual", Kind.FLOAT, "512.0");
        add("cloud_fog_end_distance", "visual", Kind.FLOAT, "2048.0");
        add("water_fog_color", "visual", Kind.COLOR, "-16448205");
        add("water_fog_start_distance", "visual", Kind.FLOAT, "-8.0");
        add("water_fog_end_distance", "visual", Kind.FLOAT, "96.0");
        add("sky_color", "visual", Kind.COLOR, "0");
        add("sunrise_sunset_color", "visual", Kind.COLOR, "0");
        add("cloud_color", "visual", Kind.COLOR, "0");
        add("cloud_height", "visual", Kind.FLOAT, "192.33");
        add("sun_angle", "visual", Kind.FLOAT, "0.0");
        add("moon_angle", "visual", Kind.FLOAT, "0.0");
        add("star_angle", "visual", Kind.FLOAT, "0.0");
        add("moon_phase", "visual", Kind.TEXT, "full_moon");
        add("star_brightness", "visual", Kind.FLOAT, "0.0");
        add("sky_occlusion", "visual", Kind.BOOL, "false");
        add("block_light_tint", "visual", Kind.COLOR, "-10100");
        add("sky_light_color", "visual", Kind.COLOR, "-1");
        add("sky_light_factor", "visual", Kind.FLOAT, "1.0");
        add("night_vision_color", "visual", Kind.COLOR, "-6710887");
        add("ambient_light_color", "visual", Kind.COLOR, "-16777216");
        add("default_dripstone_particle", "visual", Kind.TEXT, "dripping");
        add("ambient_particles", "visual", Kind.LIST, "");

        // audio (4)
        add("background_music", "audio", Kind.TEXT, "");
        add("music_volume", "audio", Kind.FLOAT, "1.0");
        add("ambient_sounds", "audio", Kind.TEXT, "");
        add("firefly_bush_sounds", "audio", Kind.BOOL, "false");

        // gameplay (23)
        add("sky_light_level", "gameplay", Kind.FLOAT, "15.0");
        add("can_start_raid", "gameplay", Kind.BOOL, "true");
        add("water_evaporates", "gameplay", Kind.BOOL, "false");
        add("bed_rule", "gameplay", Kind.TEXT, "sleep_at_night");
        add("straw_bed_rule", "gameplay", Kind.TEXT, "break_on_leave");
        add("respawn_anchor_works", "gameplay", Kind.BOOL, "false");
        add("nether_portal_spawns_piglins", "gameplay", Kind.BOOL, "false");
        add("fast_lava", "gameplay", Kind.BOOL, "false");
        add("flames_extinguish_faster", "gameplay", Kind.BOOL, "false");
        add("eyeblossom_open", "gameplay", Kind.TEXT, "default");
        add("turtle_egg_hatch_chance", "gameplay", Kind.FLOAT, "0.002");
        add("piglins_zombify", "gameplay", Kind.BOOL, "true");
        add("snow_golem_melts", "gameplay", Kind.BOOL, "false");
        add("creaking_active", "gameplay", Kind.BOOL, "false");
        add("surface_slime_spawn_chance", "gameplay", Kind.FLOAT, "0.0");
        add("cat_morning_gift_chance", "gameplay", Kind.FLOAT, "0.0");
        add("bees_stay_in_hive", "gameplay", Kind.BOOL, "false");
        add("monsters_burn", "gameplay", Kind.BOOL, "false");
        add("patrols_spawn", "gameplay", Kind.BOOL, "true");
        add("natural_mob_spawns", "gameplay", Kind.TEXT, "");
        add("worldgen_mob_spawn_chance", "gameplay", Kind.FLOAT, "0.1");
        add("villager_activity", "gameplay", Kind.TEXT, "idle");
        add("baby_villager_activity", "gameplay", Kind.TEXT, "idle");
    }

    public static Set<String> names() {
        return VALUES.keySet();
    }

    public static int count() {
        return VALUES.size();
    }

    public static Value value(String name) {
        return VALUES.get(name);
    }

    public static float floatValue(String name) {
        Value v = VALUES.get(name);
        return v == null ? 0.0F : Float.parseFloat(v.raw());
    }

    public static int colorValue(String name) {
        Value v = VALUES.get(name);
        return v == null ? 0 : Integer.parseInt(v.raw());
    }

    public static boolean boolValue(String name) {
        Value v = VALUES.get(name);
        return v != null && Boolean.parseBoolean(v.raw());
    }

    public static String textValue(String name) {
        Value v = VALUES.get(name);
        return v == null ? "" : v.raw();
    }

    /** Range transcribed for the one attribute that declares one explicitly. */
    public static float[] range(String name) {
        return "sky_light_level".equals(name) ? new float[] {0.0F, 15.0F} : null;
    }
}

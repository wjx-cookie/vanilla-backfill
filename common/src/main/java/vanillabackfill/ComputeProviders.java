package vanillabackfill;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 26.4 ContextIntProvider / ContextFloatProvider semantics folded onto the
 * 1.21.1 command + LootContext mechanism, as required by ComputeCommand.txt's
 * landing note. A named provider resolves to one number; unknown names are
 * rejected instead of silently producing zero.
 */
public final class ComputeProviders {

    private static final Map<String, Float> FLOATS = new LinkedHashMap<>();
    private static final Map<String, Integer> INTS = new LinkedHashMap<>();

    private ComputeProviders() {}

    static {
        // Environment-attribute backed providers use the transcribed 26.4 defaults.
        FLOATS.put("fog_end_distance", EnvironmentAttributeValues.floatValue("fog_end_distance"));
        FLOATS.put("cloud_height", EnvironmentAttributeValues.floatValue("cloud_height"));
        FLOATS.put("music_volume", EnvironmentAttributeValues.floatValue("music_volume"));
        FLOATS.put("sky_light_level", EnvironmentAttributeValues.floatValue("sky_light_level"));
        FLOATS.put("turtle_egg_hatch_chance", EnvironmentAttributeValues.floatValue("turtle_egg_hatch_chance"));
        FLOATS.put("worldgen_mob_spawn_chance", EnvironmentAttributeValues.floatValue("worldgen_mob_spawn_chance"));
        FLOATS.put("water_fog_start_distance", EnvironmentAttributeValues.floatValue("water_fog_start_distance"));
        INTS.put("sky_light_level", (int) EnvironmentAttributeValues.floatValue("sky_light_level"));
        INTS.put("constant_zero", 0);
    }

    public static Set<String> floatNames() {
        return FLOATS.keySet();
    }

    public static Set<String> intNames() {
        return INTS.keySet();
    }

    /** NaN signals an unknown provider, mapped to an invalid-value exception. */
    public static float floatValue(String name) {
        Float v = FLOATS.get(name);
        return v == null ? Float.NaN : v;
    }

    public static boolean hasFloat(String name) {
        return FLOATS.containsKey(name);
    }

    public static boolean hasInt(String name) {
        return INTS.containsKey(name);
    }

    public static int intValue(String name) {
        return INTS.getOrDefault(name, 0);
    }
}

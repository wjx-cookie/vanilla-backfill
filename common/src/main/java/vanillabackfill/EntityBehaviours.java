package vanillabackfill;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Content-entity constants and predicates from world/entity/**.txt. Only
 * server-side observable values are kept: attributes, radii, tick counts,
 * size ratios, sound-branch decisions and AI goal priorities.
 */
public final class EntityBehaviours {

    private static final Map<String, Map<String, Number>> CONSTANTS = new LinkedHashMap<>();

    private EntityBehaviours() {}

    private static void put(String entity, String key, Number value) {
        CONSTANTS.computeIfAbsent(entity, k -> new LinkedHashMap<>()).put(key, value);
    }

    static {
        // HappyGhast.txt
        put("happy_ghast", "big_limit_radius", 64);
        put("happy_ghast", "radius_buffer", 16);
        put("happy_ghast", "fast_heal_ticks", 20);
        put("happy_ghast", "slow_heal_ticks", 600);
        put("happy_ghast", "max_passengers", 4);
        put("happy_ghast", "load_stillness_grace", 60);
        put("happy_ghast", "stillness_timeout_max", 10);
        put("happy_ghast", "panic_speed", 2.0F);
        put("happy_ghast", "baby_size_ratio", 0.2375F);
        put("happy_ghast", "baby_eye_height", 0.46875F);
        put("happy_ghast", "wander_radius", 16);
        put("happy_ghast", "tempt_distance", 7.0F);
        // CopperGolem.txt
        put("copper_golem", "required_path_length", 48.0F);
        put("copper_golem", "move_speed", 0.2F);
        put("copper_golem", "step_height", 1.0F);
        put("copper_golem", "max_health", 12.0F);
        put("copper_golem", "carry_cooldown_min", 60);
        put("copper_golem", "carry_cooldown_max", 100);
        // Creaking.txt
        put("creaking", "max_health", 1.0F);
        put("creaking", "move_speed", 0.4F);
        put("creaking", "attack_damage", 3.0F);
        put("creaking", "follow_range", 32.0F);
        put("creaking", "step_height", 1.0625F);
        put("creaking", "xp_reward", 0);
        // Nautilus.txt
        put("nautilus", "total_air_supply", 300);
        put("nautilus", "baby_size_ratio", 0.5F);
        // SulfurCube.txt
        put("sulfur_cube", "split_count", 2);
        put("sulfur_cube", "max_size", 2);
        put("sulfur_cube", "min_size", 1);
        put("sulfur_cube", "pickup_timer", 100);
        put("sulfur_cube", "push_distance_threshold", 1.3F);
        put("sulfur_cube", "player_max_push_speed", 0.5F);
        put("sulfur_cube", "player_push_coefficient", 0.3F);
        put("sulfur_cube", "vehicle_push_coefficient", 0.16F);
        put("sulfur_cube", "vertical_push_coefficient", 0.3F);
        put("sulfur_cube", "horizontal_hit_angle_scale", 1.6F);
        put("sulfur_cube", "vertical_hit_angle_scale", 0.5F);
        put("sulfur_cube", "vertical_pos_angle_scale", 0.8F);
        put("sulfur_cube", "knockback_damping", 0.25F);
        // Parched.txt
        put("parched", "max_health", 16.0F);
        put("parched", "weakness_arrow_ticks", 600);
        put("parched", "hard_attack_interval", 50);
        put("parched", "normal_attack_interval", 70);
        // IceBall.txt
        put("ice_ball", "base_damage", 1.3F);
    }

    public static Set<String> entities() {
        return CONSTANTS.keySet();
    }

    public static Map<String, Number> constants(String entity) {
        return CONSTANTS.getOrDefault(entity, Map.of());
    }

    public static int constantCount() {
        int total = 0;
        for (Map<String, Number> map : CONSTANTS.values()) {
            total += map.size();
        }
        return total;
    }

    /** HappyGhast: baby size = adult * 0.2375, eye height 0.46875. */
    public static float happyGhastBabySize(float adultSize) {
        return adultSize * 0.2375F;
    }

    /** CopperGolem: waxed when nextWeatheringTick == -2, unwaxed -1. */
    public static boolean copperGolemWaxed(long nextWeatheringTick) {
        return nextWeatheringTick == -2L;
    }

    public static long copperGolemWeatherTick(boolean waxed) {
        return waxed ? -2L : -1L;
    }

    /** CopperGolem navigation path penalty constants. */
    public static float copperGolemPathMalus(String kind) {
        return switch (kind) {
            case "fire", "danger" -> -1.0F;
            case "near_fire", "near_damage" -> 16.0F;
            default -> 0.0F;
        };
    }

    /** SulfurCube: lit when fuse >= 0. */
    public static boolean sulfurCubeLit(int fuse) {
        return fuse >= 0;
    }

    /** Parched: weakness arrow lasts 600 ticks. */
    public static int parchedWeaknessTicks() {
        return 600;
    }

    /** IceBall: ceil(clamp(deltaLength * 1.3, 0, Integer.MAX_VALUE)). */
    public static int iceBallDamage(double deltaLength) {
        double value = Math.max(0.0D, Math.min(Integer.MAX_VALUE, deltaLength * 1.3D));
        return (int) Math.ceil(value);
    }

    /** Nautilus ambient sound branch: baby x underwater. */
    public static String nautilusSound(String family, boolean baby, boolean underwater) {
        return "nautilus_" + (baby ? "baby_" : "") + family + (underwater ? "" : "_on_land");
    }
}

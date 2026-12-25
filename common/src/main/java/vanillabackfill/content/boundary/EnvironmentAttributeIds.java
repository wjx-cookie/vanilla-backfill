package vanillabackfill.content.boundary;

import java.util.LinkedHashMap;
import java.util.Map;

/** Card environment_attributes: 26.4 EnvironmentAttributes.java (decompiled)
 *  registers 52 attributes into BuiltInRegistries.ENVIRONMENT_ATTRIBUTE.
 *  1.21.1 has NO ENVIRONMENT_ATTRIBUTE registry, EnvironmentAttributeLayer /
 *  EnvironmentAttributeMap / EnvironmentAttributeSystem, layer interpolation,
 *  /environmentattribute command, EnvironmentAttributeCheck loot predicate
 *  or the two EnvironmentAttributeValue number providers. Its native carrier
 *  for the "biome effects" half is net.minecraft.world.level.biome.
 *  BiomeSpecialEffects (fog/sky/water fog/ambient sound/particle/music),
 *  which is audited here but NOT rewritten: 26.4's 52-entry layered
 *  attribute system is a 26.4-only whole system, so the exact ids and
 *  default expressions are pinned instead of silently fabricating a
 *  lookalike registry. Pinned by verify_backfill.py's 5p axis against the
 *  26.4 source and pinned client.jar. */
public final class EnvironmentAttributeIds {
    private EnvironmentAttributeIds() {}

    /** Exact 26.4 registered ids -> exact defaultValue(...) expression. */
    public static final Map<String, String> ATTRIBUTES = new LinkedHashMap<>();
    static {
        attr("visual/fog_color", "ARGB.vector3fFromRGB24(0)");
        attr("visual/fog_start_distance", "0.0F");
        attr("visual/fog_end_distance", "1024.0F");
        attr("visual/sky_fog_end_distance", "512.0F");
        attr("visual/cloud_fog_end_distance", "2048.0F");
        attr("visual/water_fog_color", "ARGB.vector3fFromRGB24(-16448205)");
        attr("visual/water_fog_start_distance", "-8.0F");
        attr("visual/water_fog_end_distance", "96.0F");
        attr("visual/sky_color", "ARGB.vector3fFromRGB24(0)");
        attr("visual/sunrise_sunset_color", "ARGB.vector4fFromARGB32(0)");
        attr("visual/cloud_color", "ARGB.vector4fFromARGB32(0)");
        attr("visual/cloud_height", "192.33F");
        attr("visual/sun_angle", "0.0F");
        attr("visual/moon_angle", "0.0F");
        attr("visual/star_angle", "0.0F");
        attr("visual/moon_phase", "MoonPhase.FULL_MOON");
        attr("visual/star_brightness", "0.0F");
        attr("visual/has_sky_occluder", "false");
        attr("visual/block_light_tint", "ARGB.vector3fFromRGB24(-10100)");
        attr("visual/sky_light_color", "ARGB.vector3fFromRGB24(-1)");
        attr("visual/sky_light_factor", "1.0F");
        attr("visual/night_vision_color", "ARGB.vector3fFromRGB24(-6710887)");
        attr("visual/ambient_light_color", "ARGB.vector3fFromRGB24(-16777216)");
        attr("visual/default_dripstone_particle", "ParticleTypes.DRIPPING_DRIPSTONE_WATER");
        attr("visual/ambient_particles", "List.of()");
        attr("audio/background_music", "BackgroundMusic.EMPTY");
        attr("audio/music_volume", "1.0F");
        attr("audio/ambient_sounds", "AmbientSounds.EMPTY");
        attr("audio/firefly_bush_sounds", "false");
        attr("gameplay/sky_light_level", "15.0F");
        attr("gameplay/can_start_raid", "true");
        attr("gameplay/water_evaporates", "false");
        attr("gameplay/bed_rule", "BedRule.CAN_SLEEP_WHEN_DARK");
        attr("gameplay/straw_bed_rule", "BedRule.DESTROY_ON_LEAVE");
        attr("gameplay/respawn_anchor_works", "false");
        attr("gameplay/nether_portal_spawns_piglin", "false");
        attr("gameplay/fast_lava", "false");
        attr("gameplay/increased_fire_burnout", "false");
        attr("gameplay/eyeblossom_open", "TriState.DEFAULT");
        attr("gameplay/turtle_egg_hatch_chance", "0.002F");
        attr("gameplay/piglins_zombify", "true");
        attr("gameplay/snow_golem_melts", "false");
        attr("gameplay/creaking_active", "false");
        attr("gameplay/surface_slime_spawn_chance", "0.0F");
        attr("gameplay/cat_waking_up_gift_chance", "0.0F");
        attr("gameplay/bees_stay_in_hive", "false");
        attr("gameplay/monsters_burn", "false");
        attr("gameplay/can_pillager_patrol_spawn", "true");
        attr("gameplay/natural_mob_spawns", "MobSpawnSettings.EMPTY");
        attr("gameplay/creature_world_gen_spawn_probability", "0.1F");
        attr("gameplay/villager_activity", "Activity.IDLE");
        attr("gameplay/baby_villager_activity", "Activity.IDLE");
    }

    private static void attr(String id, String defaultExpression) {
        ATTRIBUTES.put(id, defaultExpression);
    }

    /** 1.21.1 native carrier for the biome-effects half of this system. */
    public static final String CARRIER = "net.minecraft.world.level.biome.BiomeSpecialEffects";

    /** Exact 26.4 default values called out by the card. */
    public static final float FOG_END_DISTANCE = 1024.0F;
    public static final float SKY_FOG_END_DISTANCE = 512.0F;
    public static final float CLOUD_HEIGHT = 192.33F;
    public static final float WATER_FOG_START_DISTANCE = -8.0F;
    public static final float MUSIC_VOLUME = 1.0F;
    public static final String COMMAND = "environmentattribute";
}

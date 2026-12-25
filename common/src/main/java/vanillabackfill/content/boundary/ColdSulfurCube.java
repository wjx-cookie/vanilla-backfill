package vanillabackfill.content.boundary;

import java.util.List;

/** Card cold_sulfur_cube: 26.4
 *  data/minecraft/sulfur_cube_archetype/cold.json (exact, read by
 *  SulfurCubeArchetypes in 26.4) plus the already-landed item tag
 *  data/minecraft/tags/item/sulfur_cube_archetype/cold.json and the
 *  "cold" archetype id in SulfurIds.archetypeIds().
 *  1.21.1 HAS the native carriers BuiltInRegistries.ATTRIBUTE,
 *  AttributeModifier.Operation, the tags/item channel and
 *  net.minecraft.world.item.Item; it has NO SulfurCubeArchetype registry,
 *  no location_based_effects / knockback_modifiers / sound_settings
 *  component channel and no replace_disk effect, so the 26.4 archetype
 *  json is NOT injected and no lookalike behaviour is invented. Every
 *  exact value is pinned here and checked against the 26.4 json by the
 *  5p axis. */
public final class ColdSulfurCube {
    private ColdSulfurCube() {}

    public static final String ARCHETYPE_ID = "cold";
    public static final String ITEMS = "#minecraft:sulfur_cube_archetype/cold";
    public static final String TAG_CHANNEL = "tags/item/sulfur_cube_archetype/cold.json";
    public static final String ARCHETYPE_CHANNEL = "sulfur_cube_archetype/cold.json";

    /** Exact 26.4 attribute_modifiers (5 entries, in order). */
    public static final List<String> ATTRIBUTE_MODIFIERS = List.of(
        "minecraft:knockback_resistance|0.5|minecraft:cold_add_knockback_resistance|add_value",
        "minecraft:explosion_knockback_resistance|0.5|minecraft:cold_add_explosion_knockback_resistance|add_value",
        "minecraft:bounciness|0.10000000149011612|minecraft:cold_add_bounciness|add_value",
        "minecraft:friction_modifier|-0.9499999992549419|minecraft:cold_mul_friction_modifier|add_multiplied_total",
        "minecraft:air_drag_modifier|-0.9900000002235174|minecraft:cold_mul_air_drag_modifier|add_multiplied_total");
    /** Exact 26.4 knockback_modifiers. */
    public static final double HORIZONTAL_POWER = 0.6625D;
    public static final double VERTICAL_POWER = 0.09D;
    /** Exact 26.4 sound_settings. */
    public static final String HIT_SOUND = "minecraft:entity.sulfur_cube.fast_sliding.hit";
    public static final String PUSH_SOUND = "minecraft:entity.sulfur_cube.fast_sliding.push";
    public static final double PUSH_SOUND_COOLDOWN = 1.0D;
    public static final double PUSH_SOUND_IMPULSE_THRESHOLD = 0.05D;
    /** Exact 26.4 location_based_effects / replace_disk. */
    public static final String EFFECT_TYPE = "minecraft:replace_disk";
    public static final String BLOCK_STATE = "minecraft:frosted_ice";
    public static final int BLOCK_AGE = 0;
    public static final double RADIUS = 3.0D;
    public static final double HEIGHT = 1.0D;
    public static final List<Integer> OFFSET = List.of(0, -1, 0);
    public static final String TRIGGER_GAME_EVENT = "minecraft:block_place";
    /** requirements: on ground AND no vehicle. */
    public static final String REQUIREMENT_FLAGS = "is_on_ground";
    public static final String REQUIREMENT_VEHICLE = "minecraft:vehicle";
}

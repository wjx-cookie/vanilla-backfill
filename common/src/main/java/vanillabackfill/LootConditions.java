package vanillabackfill;

import java.util.List;
import java.util.Set;

/**
 * 26.4 loot conditions/functions folded onto the 1.21.1 static maps, from
 * LootItemFunctions.txt, LootItemConditionTypes.txt, SetRandomDyesFunction.txt,
 * EnvironmentAttributeCheck.txt, FloatValueCheck.txt and MatchBlock.txt.
 *
 * The vanilla LootItemConditions / LootItemFunctions static maps are not
 * modified; the mod owns these descriptors and its guarded hooks consult them.
 */
public final class LootConditions {

    /** Bootstrap order: the spec heading says 44, its itemised list has 42; the 42 listed are used. */
    public static final List<String> FUNCTION_TYPES = List.of(
            "set_count", "set_item", "enchant_with_levels", "enchant_randomly", "set_enchantments",
            "set_custom_data", "set_components", "furnace_smelt", "enchanted_count_increase",
            "set_damage", "set_attributes", "set_name", "exploration_map", "set_stew_effect",
            "copy_name", "set_container", "modify_container_contents", "filtered", "limit_count",
            "apply_bonus", "set_loot_table", "explosion_decay", "set_lore", "fill_player_head",
            "copy_custom_data", "copy_block_state", "set_banner_pattern", "set_potion",
            "set_random_dyes", "set_random_potion", "set_instrument", "sequence", "copy_components",
            "set_fireworks", "set_firework_explosion", "set_book_cover", "set_written_book_pages",
            "set_writable_book_pages", "toggle_tooltips", "set_ominous_bottle_amplifier",
            "set_custom_model_data", "discard_item");

    /** 21 registered condition types. */
    public static final List<String> CONDITION_TYPES = List.of(
            "inverted", "any_of", "all_of", "random_chance", "random_chance_with_enchanted_bonus",
            "entity_properties", "killed_by_player", "entity_scores", "match_block", "match_tool",
            "enchantment_levels", "survives_explosion", "damage_source_properties",
            "location_check", "weather_check", "time_check", "int_value_check",
            "float_value_check", "enchantment_active_check", "environment_attribute_check",
            "reference");

    /** The 13 new function types relative to 1.21.1. */
    public static final Set<String> NEW_FUNCTIONS = Set.of(
            "set_random_dyes", "set_random_potion", "set_instrument", "copy_components",
            "set_fireworks", "set_firework_explosion", "set_book_cover", "set_written_book_pages",
            "set_writable_book_pages", "toggle_tooltips", "set_ominous_bottle_amplifier",
            "set_custom_model_data", "discard_item");

    /** The four new condition types relative to 1.21.1. */
    public static final Set<String> NEW_CONDITIONS = Set.of(
            "int_value_check", "float_value_check", "enchantment_active_check",
            "environment_attribute_check");

    public static final int DYE_COLOR_COUNT = 16;

    private LootConditions() {}

    /** SetRandomDyesFunction: count <= 0 leaves the stack unchanged. */
    public static int dyeCount(int providerValue) {
        return Math.max(0, providerValue);
    }

    /** Sixteen dye colours drawn independently and with equal probability. */
    public static int randomDyeIndex(double random) {
        return Math.min(DYE_COLOR_COUNT - 1, (int) (random * DYE_COLOR_COUNT));
    }

    /** DiscardItem.run: always the empty stack. */
    public static boolean discardItem() {
        return true;
    }

    /** EnvironmentAttributeCheck.test: expected value equals the read value. */
    public static boolean environmentAttributeCheck(Object expected, Object actual) {
        return expected == null ? actual == null : expected.equals(actual);
    }

    public static boolean positionAttributeRequired(boolean positional) {
        return positional;
    }

    /** FloatValueCheck / IntValueCheck: no constant folding. */
    public static Object constantValue() {
        return null;
    }

    public static boolean rangeCheck(double value, double min, double max) {
        return value >= min && value <= max;
    }

    /** MatchBlock.requiredContextParams. */
    public static boolean needsBlockEntity(boolean predicateMatchesBlockEntity) {
        return predicateMatchesBlockEntity;
    }

    public static boolean matchBlock(boolean statePresent, boolean stateMatches, boolean entityMatches) {
        return statePresent && stateMatches && entityMatches;
    }

    /** Inline list form is only allowed for the sequence function. */
    public static boolean inlineAllowed(String type) {
        return "sequence".equals(type);
    }
}

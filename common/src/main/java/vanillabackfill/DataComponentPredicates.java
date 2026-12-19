package vanillabackfill;

import java.util.List;
import java.util.Set;

/**
 * core/component/predicates/*.txt. 26.4 registers 16 predicate types into a
 * registry 1.21.1 does not have; the mod owns that table and the 64-entry
 * partial-predicate cap is kept as a hard constraint.
 */
public final class DataComponentPredicates {

    public static final List<String> TYPES = List.of(
            "damage", "enchantments", "stored_enchantments", "potion_contents", "custom_data",
            "container", "bundle_contents", "firework_explosion", "fireworks",
            "writable_book_content", "written_book_content", "attribute_modifiers",
            "trim", "jukebox_playable", "villager_type", "custom_model_data");

    public static final int PARTIAL_PREDICATE_LIMIT = 64;

    private DataComponentPredicates() {}

    public static int count() {
        return TYPES.size();
    }

    public static boolean typeKnown(String name) {
        return TYPES.contains(name);
    }

    /** The 64-entry cap is a load-time constraint, not a runtime truncation. */
    public static boolean partialListValid(int entries) {
        return entries <= PARTIAL_PREDICATE_LIMIT;
    }

    /** Writing a component type name means "this component exists" (AnyValue). */
    public static boolean isAnyValueForm(boolean fromComponentTypeRegistry) {
        return fromComponentTypeRegistry;
    }

    /** ContainerPredicate.matches: only non-empty items take part. */
    public static boolean containerMatches(boolean predicatePresent, boolean nonEmptyItemsMatch) {
        return !predicatePresent || nonEmptyItemsMatch;
    }

    public static Set<String> typesAsSet() {
        return Set.copyOf(TYPES);
    }
}

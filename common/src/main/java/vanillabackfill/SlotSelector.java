package vanillabackfill;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * world/item/slot/*.txt folded onto 1.21.1 Container access. Six source type
 * names are literal data-file values, so they are preserved exactly.
 */
public final class SlotSelector {

    public static final List<String> SOURCE_TYPES = List.of(
            "group", "filtered", "limit_slots", "slot_range", "contents", "empty");

    public static final Set<String> RANGE_SOURCES = Set.of("entity_targets", "block_entity_targets", "container");

    private SlotSelector() {}

    /** RangeSlotSource: no source written means "container". */
    public static String defaultRangeSource() {
        return "container";
    }

    public static boolean rangeSourceValid(String source) {
        return RANGE_SOURCES.contains(source);
    }

    /** LimitSlotSource: positive integer codec, 0 and negatives rejected. */
    public static boolean limitValid(int limit) {
        return limit >= 1;
    }

    public static List<Integer> limit(List<Integer> slots, int limit) {
        return new ArrayList<>(slots.subList(0, Math.min(limit, slots.size())));
    }

    /** EmptySlotSource has size 0 and no side effects. */
    public static int emptySize() {
        return 0;
    }

    /** CountingModifier: only a successful set increments the count. */
    public static int countingModifier(int previousCount, boolean setSucceeded) {
        return setSucceeded ? previousCount + 1 : previousCount;
    }

    /** SlotCollection.of(singleSlotAccess): size 1. */
    public static int singleCollectionSize() {
        return 1;
    }

    /** RangeSlotSource.provide: a non-slot-provider source silently yields empty. */
    public static boolean silentEmpty(boolean sourceIsSlotProvider) {
        return !sourceIsSlotProvider;
    }
}

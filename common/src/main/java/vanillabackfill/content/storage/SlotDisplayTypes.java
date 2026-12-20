package vanillabackfill.content.storage;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/**
 * 26.4 registers slot display types in BuiltInRegistries.SLOT_DISPLAY; 1.21.1
 * has no such built-in registry. The normal mod-side carrier is an id-keyed
 * type table in the minecraft: namespace, consulted by the data-driven
 * display layer. Every id is a 26.4 SlotDisplay.java nested class name.
 */
public final class SlotDisplayTypes {
    private SlotDisplayTypes() {}

    private static final Map<ResourceLocation, SlotDisplay.Type<?>> TYPES = new LinkedHashMap<>();

    public static final SlotDisplay.Type<SlotDisplay.Empty> EMPTY = register("empty");
    public static final SlotDisplay.Type<SlotDisplay.Composite> COMPOSITE = register("composite");
    public static final SlotDisplay.Type<SlotDisplay.ItemStackSlot> ITEM_STACK = register("item_stack");
    public static final SlotDisplay.Type<?> ANY_FUEL = register("any_fuel");
    public static final SlotDisplay.Type<?> ITEM = register("item");
    public static final SlotDisplay.Type<?> TAG = register("tag");
    public static final SlotDisplay.Type<?> SMITHING_TRIM_DEMO = register("smithing_trim_demo");
    public static final SlotDisplay.Type<?> DYED_SLOT_DEMO = register("dyed_slot_demo");
    public static final SlotDisplay.Type<?> WITH_REMAINDER = register("with_remainder");

    private static <T extends SlotDisplay> SlotDisplay.Type<T> register(String path) {
        SlotDisplay.Type<T> type = new SlotDisplay.Type<>(vanillabackfill.content.StorageBasics.vanilla(path));
        TYPES.put(type.id(), type);
        return type;
    }

    /** Called from the group registration window; keeps static init honest. */
    public static void register() {
        // Static fields above are the registration; this method is the
        // explicit lifecycle hook so loading order is not an accident.
        for (SlotDisplay.Type<?> type : TYPES.values()) {
            if (type.id() == null) throw new IllegalStateException("slot display type without id");
        }
    }

    public static SlotDisplay.Type<?> byId(ResourceLocation id) {
        return TYPES.get(id);
    }

    public static int size() {
        return TYPES.size();
    }
}

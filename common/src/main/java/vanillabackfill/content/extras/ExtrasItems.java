package vanillabackfill.content.extras;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** Item-identity layer for the cushion and sulfur_cube_spawn_egg cards.
 *  1.21.1's native ITEM registry carries plain Item instances; the 26.4
 *  CushionItem / SpawnEggItem behaviours and their components have no
 *  1.21.1 carrier and are explicit gaps, not approximated here. */
public final class ExtrasItems {
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static boolean registered;
    private ExtrasItems() {}

    public static synchronized void register() {
        if (registered) return;
        for (String id : ExtrasIds.itemIds()) {
            Item.Properties props = new Item.Properties();
            if (id.endsWith("_cushion")) props = props.stacksTo(16); // 26.4 CushionItem
            ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM,
                    vanillabackfill.content.Extras.vanilla(id), new Item(props)));
        }
        registered = true;
    }

    public static Item get(String id) {
        register();
        return ITEMS.get(id);
    }
}

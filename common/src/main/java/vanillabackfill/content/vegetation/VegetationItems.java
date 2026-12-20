package vanillabackfill.content.vegetation;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

/** BlockItems for landed vegetation blocks, in the ITEM registry window. */
public final class VegetationItems {
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static boolean registered;
    private VegetationItems() {}

    public static synchronized void register() {
        if (registered) return;
        for (String id : VegetationBlocks.all().keySet()) {
            register(id, new BlockItem(VegetationBlocks.get(id), new Item.Properties()));
        }
        registered = true;
    }

    private static void register(String id, Item item) {
        ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM,
                vanillabackfill.content.Vegetation.vanilla(id), item));
    }

    public static Item get(String id) {
        register();
        return ITEMS.get(id);
    }
}

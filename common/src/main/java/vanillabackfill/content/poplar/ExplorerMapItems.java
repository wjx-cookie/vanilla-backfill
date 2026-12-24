package vanillabackfill.content.poplar;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** Card explorer_maps: 26.4 assets/minecraft/items/explorer_pottery_sherd.json
 *  and the exact model/texture are injected; 1.21.1 HAS BuiltInRegistries.ITEM
 *  and the pottery-sherd item shape, so the identity is a native carrier
 *  (the decorated_pot_pattern data registry itself is 26.4-only). */
public final class ExplorerMapItems {
    public static final String SHERD_ID = "explorer_pottery_sherd";
    private static boolean registered;
    private ExplorerMapItems() {}

    public static synchronized void register() {
        if (registered) return;
        Registry.register(BuiltInRegistries.ITEM,
                vanillabackfill.content.ContentSets.vanilla(SHERD_ID),
                new Item(new Item.Properties()));
        registered = true;
    }
}

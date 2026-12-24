package vanillabackfill.content.mounts;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** Four 26.4 spawn-egg item identities. 1.21.1 HAS SpawnEggItem but no
 *  component-shaped egg registration; these are identity-layer carriers
 *  (same as the landed sulfur_cube_spawn_egg / frostbite_spawn_egg). */
public final class MountItems {
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static boolean registered;
    private MountItems() {}

    public static synchronized void register() {
        if (registered) return;
        for (String id : MountIds.itemIds()) {
            ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM,
                    vanillabackfill.content.Mounts.vanilla(id),
                    new Item(new Item.Properties())));
        }
        registered = true;
    }

    public static Item get(String id) {
        register();
        return ITEMS.get(id);
    }
}

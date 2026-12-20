package vanillabackfill.content.vegetation;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.Item;

/**
 * Cards blue_egg / brown_egg. 26.4 Items.java registers both as EggItem with
 * stacksTo(16) and a delayedHolderComponent(DataComponents.CHICKEN_VARIANT,
 * ChickenVariants.COLD / WARM). 1.21.1 has native EggItem and stacksTo, so
 * the items, their models/textures and lang entries land here.
 *
 * The CHICKEN_VARIANT component and "hatch the matching chicken variant"
 * behaviour are NOT implemented yet: 26.4's chicken_variant registry
 * (ClientAsset, ModelAndTexture, SpawnPrioritySelectors,
 * Registries.CHICKEN_VARIANT) has no 1.21.1 equivalent. See known_diffs.md.
 * These eggs therefore throw/hatch like 1.21.1's ordinary egg for now;
 * nothing pretends the variant behaviour is done.
 */
public final class VegetationEggs {
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static boolean registered;
    private VegetationEggs() {}

    public static synchronized void register() {
        if (registered) return;
        register("blue_egg", new EggItem(new Item.Properties().stacksTo(16)));
        register("brown_egg", new EggItem(new Item.Properties().stacksTo(16)));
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

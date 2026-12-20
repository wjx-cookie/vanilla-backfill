package vanillabackfill.content.mayhem;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** Cards spear / nautilus_armor / netherite_horse_armor, item layer only.
 *
 *  26.4 Items.java registers these through Item.Properties.spear(
 *  ToolMaterial, nine floats), .nautilusArmor(ArmorMaterials) and
 *  .horseArmor(ArmorMaterials), all of which are 26.4-only component
 *  constructors. 1.21.1 has no ToolMaterial/ArmorMaterials registry, no
 *  BlocksAttacks / AttackRange / spear component, and no nautilus entity,
 *  so there is no native carrier for the observable behaviour.
 *
 *  What lands here is exactly the vanilla-namespace item identity:
 *  stacksTo(1) items whose models, textures, lang keys, recipes and
 *  recipe-book advancements come from the injected 26.4 asset layer.
 *  They do NOT jab, charge, equip a mount or fire the 26.4 spear damage
 *  type; those are explicit gaps in docs/known_diffs.md, not silent
 *  approximations dressed up as behaviour. */
public final class MayhemItems {
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static boolean registered;
    private MayhemItems() {}

    public static synchronized void register() {
        if (registered) return;
        for (String id : MayhemIds.itemIds()) {
            put(id, new Item(new Item.Properties().stacksTo(1)));
        }
        registered = true;
    }

    private static void put(String id, Item item) {
        ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM,
                vanillabackfill.content.Mayhem.vanilla(id), item));
    }

    public static Item get(String id) {
        register();
        return ITEMS.get(id);
    }
}

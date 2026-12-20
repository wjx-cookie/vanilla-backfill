package vanillabackfill.content.copper;

import java.util.LinkedHashSet;
import java.util.Set;

/** Every id the copper age group owns, in the vanilla namespace. The
 *  injector reads itemIds() to select 26.4 assets/data for landed cards
 *  only, and soundIds() for the exact-audio hard gate.
 *
 *  Landed so far: step 5 items (copper_nugget / copper_tools / copper_armor /
 *  copper_horse_armor). Steps 1-4 (weathering blocks, copper chest, golem
 *  statue, copper golem, shelf) are not declared until their cards land. */
public final class CopperIds {
    private CopperIds() {}

    public static Set<String> blockIds() {
        return new LinkedHashSet<>();
    }

    /** Exact 26.4 item ids, verified against 26.4 Items.java:
     *  COPPER_NUGGET (2527), COPPER_SWORD/SHOVEL/PICKAXE/AXE/HOE (1630-1634),
     *  COPPER_HELMET/CHESTPLATE/LEGGINGS/BOOTS (1688-1695),
     *  COPPER_HORSE_ARMOR (2396). None exist in 1.21.1. */
    public static Set<String> itemIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "copper_nugget",
            "copper_sword", "copper_shovel", "copper_pickaxe", "copper_axe", "copper_hoe",
            "copper_helmet", "copper_chestplate", "copper_leggings", "copper_boots",
            "copper_horse_armor"
        ));
    }

    /** 26.4 SoundEvents.ARMOR_EQUIP_COPPER = "item.armor.equip_copper"
     *  (SoundEvents.java:83); absent from 1.21.1 and gated on exact audio. */
    public static Set<String> soundIds() {
        return new LinkedHashSet<>(java.util.List.of("item.armor.equip_copper"));
    }
}

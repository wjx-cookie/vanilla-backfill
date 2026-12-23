package vanillabackfill.content.mayhem;

import java.util.LinkedHashSet;
import java.util.Set;

/** Every id the 1.21.11 batch owns, in the vanilla namespace. The injector
 *  reads itemIds() to select 26.4 assets/data for landed cards only, and
 *  soundIds() for the exact-audio hard gate.
 *
 *  Landed in this batch: the item-identity / recipe / asset layer of
 *  spear (7 tiers), nautilus_armor (5 tiers) and netherite_horse_armor.
 *  The 26.4 spear component (.spear(ToolMaterial, ...)), the nautilus
 *  entity and the equipment-wear/charge behaviours have NO 1.21.1
 *  carrier yet; see docs/known_diffs.md. No soundIds() is declared here on
 *  purpose: this batch registers no exact 26.4 sound events. */
public final class MayhemIds {
    private MayhemIds() {}

    /** 26.4 Items.java: 2497-2519 (WOODEN/STONE/COPPER/IRON/GOLDEN/
     *  DIAMOND/NETHERITE_SPEAR), 2622-2628 (5 nautilus armours) and 2400
     *  (NETHERITE_HORSE_ARMOR). None of these ids exist in 1.21.1. */
    /** Card breath_of_the_nautilus: 26.4 MobEffects.BREATH_OF_THE_NAUTILUS. */
    public static Set<String> mobEffectIds() {
        return new LinkedHashSet<>(java.util.List.of("breath_of_the_nautilus"));
    }

    public static Set<String> itemIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "wooden_spear", "stone_spear", "copper_spear", "iron_spear",
            "golden_spear", "diamond_spear", "netherite_spear",
            "copper_nautilus_armor", "iron_nautilus_armor", "golden_nautilus_armor",
            "diamond_nautilus_armor", "netherite_nautilus_armor",
            "netherite_horse_armor"
        ));
    }
}

package vanillabackfill.content.copper;

import java.util.LinkedHashSet;
import java.util.Set;

/** Every id the copper age group owns, in the vanilla namespace. The
 *  injector reads itemIds() to select 26.4 assets/data for landed cards
 *  only, and soundIds() for the exact-audio hard gate.
 *
 *  Landed so far: step 1 weathering_copper_blocks (24 block ids),
 *  step 2 copper_chest (8 block ids + 6 hinge sounds),
 *  step 3 copper_golem_statue (8 block ids + 1 pose sound),
 *  step 4 copper_golem (spawn egg + 19-1 entity sounds), and step 5
 *  items (copper_nugget / copper_tools / copper_armor / copper_horse_armor).
 *  The shelf card (step 4 too) declares its 13 blocks in shelfBlockIds()
 *  and its 6 exact sounds in soundIds(), now that it has landed. */
public final class CopperIds {
    private CopperIds() {}

    /** Card weathering_copper_blocks: the five landed 26.4
     *  WeatheringCopperCollection sets, each 4 weathering + 4 waxed ids.
     *  Verified against 26.4 WeatheringCopperCollection.PREFIXES and the
     *  49-id blockstates diff against 1.21.1; none exist in 1.21.1. */
    public static Set<String> blockIds() {
        // Explicit literals: the injector and verify_backfill.py read this
        // method's string literals to select the 26.4 asset/data channels.
        return new LinkedHashSet<>(java.util.List.of(
            "copper_bars", "exposed_copper_bars", "weathered_copper_bars", "oxidized_copper_bars",
            "waxed_copper_bars", "waxed_exposed_copper_bars", "waxed_weathered_copper_bars", "waxed_oxidized_copper_bars",
            "copper_chain", "exposed_copper_chain", "weathered_copper_chain", "oxidized_copper_chain",
            "waxed_copper_chain", "waxed_exposed_copper_chain", "waxed_weathered_copper_chain", "waxed_oxidized_copper_chain",
            "copper_lantern", "exposed_copper_lantern", "weathered_copper_lantern", "oxidized_copper_lantern",
            "waxed_copper_lantern", "waxed_exposed_copper_lantern", "waxed_weathered_copper_lantern", "waxed_oxidized_copper_lantern",
            // card copper_chest: 26.4 COPPER_CHEST collection + COPPER_CHESTS tag
            "copper_chest", "exposed_copper_chest", "weathered_copper_chest", "oxidized_copper_chest",
            "waxed_copper_chest", "waxed_exposed_copper_chest", "waxed_weathered_copper_chest", "waxed_oxidized_copper_chest",
            // card copper_golem_statue: 26.4 COPPER_GOLEM_STATUE collection + tag
            "copper_golem_statue", "exposed_copper_golem_statue", "weathered_copper_golem_statue", "oxidized_copper_golem_statue",
            "waxed_copper_golem_statue", "waxed_exposed_copper_golem_statue", "waxed_weathered_copper_golem_statue", "waxed_oxidized_copper_golem_statue"
        ));
    }

    /** Card shelf: the 13 26.4 wooden shelves (Blocks.java:1254-1373,
     *  BlockEntityTypes.java:178-194). pale_oak_shelf is also declared by
     *  pale_oak_set's id list; the union is de-duplicated by the injector. */
    public static Set<String> shelfBlockIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "acacia_shelf", "bamboo_shelf", "birch_shelf", "cherry_shelf",
            "crimson_shelf", "dark_oak_shelf", "jungle_shelf", "mangrove_shelf",
            "oak_shelf", "pale_oak_shelf", "poplar_shelf", "spruce_shelf",
            "warped_shelf"
        ));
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
            "copper_horse_armor",
            // card copper_golem: 26.4 Items.java:2197 registerSpawnEgg
            "copper_golem_spawn_egg"
        ));
    }

    /** 26.4 SoundEvents.ARMOR_EQUIP_COPPER = "item.armor.equip_copper"
     *  (SoundEvents.java:83); the 6 copper-chest hinge ids are
     *  SoundEvents.java:294-299 (open/close x 3 weathering branches).
     *  All absent from 1.21.1 and gated on exact audio. */
    public static Set<String> soundIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "item.armor.equip_copper",
            "block.copper_chest.open", "block.copper_chest.close",
            "block.copper_chest_weathered.open", "block.copper_chest_weathered.close",
            "block.copper_chest_oxidized.open", "block.copper_chest_oxidized.close",
            // CopperGolemStatueBlock.updatePose (SoundEvents.java:318)
            "entity.copper_golem_become_statue",
            // card copper_golem: SoundEvents.java:302-320 (18 more ids)
            "entity.copper_golem.step", "entity.copper_golem.hurt", "entity.copper_golem.death",
            "entity.copper_golem_weathered.step", "entity.copper_golem_weathered.hurt",
            "entity.copper_golem_weathered.death",
            "entity.copper_golem_oxidized.step", "entity.copper_golem_oxidized.hurt",
            "entity.copper_golem_oxidized.death",
            "entity.copper_golem.spin", "entity.copper_golem_weathered.spin",
            "entity.copper_golem_oxidized.spin",
            "entity.copper_golem.no_item_get", "entity.copper_golem.no_item_no_get",
            "entity.copper_golem.item_drop", "entity.copper_golem.item_no_drop",
            "entity.copper_golem.spawn", "entity.copper_golem.shear",
            // card shelf: SoundEvents.java:987-992, all absent from 1.21.1
            "block.shelf.activate", "block.shelf.deactivate",
            "block.shelf.multi_swap", "block.shelf.place_item",
            "block.shelf.single_swap", "block.shelf.take_item"
        ));
    }
}

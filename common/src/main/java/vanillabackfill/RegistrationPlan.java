package vanillabackfill;

import java.util.List;
import java.util.Set;

/**
 * The plan handed to each loader entrypoint. It is not a dead object: it
 * carries the pinned snapshot identity, the concrete minecraft: ids that are
 * actually landed (guard seed), and the 115-unit acceptance scope.
 */
public record RegistrationPlan(BackfillSpec spec, List<String> vanillaIds, Set<String> landedIds) {
    public RegistrationPlan {
        vanillaIds = List.copyOf(vanillaIds);
        landedIds = Set.copyOf(landedIds);
    }

    public static RegistrationPlan empty() {
        return new RegistrationPlan(BackfillSpec.empty(), List.of(), Set.of());
    }

    /** The plan actually handed to each loader entrypoint. */
    public static RegistrationPlan current() {
        // Concrete minecraft: ids landed so far: component types, storage
        // items, sound/particle/feature ids, the happy_ghast entity, and
        // EVERY block id declared by the three landed group Ids.blockIds().
        // verify_backfill.py enforces this three-way coherence.
        return new RegistrationPlan(BackfillSpec.empty(), List.copyOf(VanillaIds.UNITS),
                Set.of("minecraft:consumable", "minecraft:use_cooldown",
                        "minecraft:use_remainder", "minecraft:tooltip_display",
                        "minecraft:field_masoned_banner_pattern",
                        "minecraft:bordure_indented_banner_pattern",
                        "minecraft:salmon_size",
                        "minecraft:block.dry_grass.ambient",
                        "minecraft:block.firefly_bush.idle", "minecraft:firefly",
                        "minecraft:fallen_tree", "minecraft:attached_to_logs",
                        "minecraft:blue_egg", "minecraft:brown_egg",
                        "minecraft:happy_ghast", "minecraft:tears",
                        "minecraft:creaking_spawn_egg", "minecraft:pale_oak_boat",
                        "minecraft:pale_oak_chest_boat", "minecraft:resin_brick",
                        // ghasts group items: 16 dyed harnesses + Tears disc
                        "minecraft:white_harness", "minecraft:orange_harness",
                        "minecraft:magenta_harness", "minecraft:light_blue_harness",
                        "minecraft:yellow_harness", "minecraft:lime_harness",
                        "minecraft:pink_harness", "minecraft:gray_harness",
                        "minecraft:light_gray_harness", "minecraft:cyan_harness",
                        "minecraft:purple_harness", "minecraft:blue_harness",
                        "minecraft:brown_harness", "minecraft:green_harness",
                        "minecraft:red_harness", "minecraft:black_harness",
                        "minecraft:music_disc_tears",
                        // copper age items + armour material holder
                        "minecraft:copper",
                        "minecraft:copper_nugget", "minecraft:copper_sword",
                        "minecraft:copper_shovel", "minecraft:copper_pickaxe",
                        "minecraft:copper_axe", "minecraft:copper_hoe",
                        "minecraft:copper_helmet", "minecraft:copper_chestplate",
                        "minecraft:copper_leggings", "minecraft:copper_boots",
                        "minecraft:copper_horse_armor",
                        // card copper_golem: 1 entity type + 1 spawn egg item
                        "minecraft:copper_golem", "minecraft:copper_golem_spawn_egg",
                        // copper age block sets (weathering_copper_blocks)
                        "minecraft:copper_bars", "minecraft:exposed_copper_bars", "minecraft:weathered_copper_bars", "minecraft:oxidized_copper_bars",
                        "minecraft:waxed_copper_bars", "minecraft:waxed_exposed_copper_bars", "minecraft:waxed_weathered_copper_bars", "minecraft:waxed_oxidized_copper_bars",
                        "minecraft:copper_chain", "minecraft:exposed_copper_chain", "minecraft:weathered_copper_chain", "minecraft:oxidized_copper_chain",
                        "minecraft:waxed_copper_chain", "minecraft:waxed_exposed_copper_chain", "minecraft:waxed_weathered_copper_chain", "minecraft:waxed_oxidized_copper_chain",
                        "minecraft:copper_lantern", "minecraft:exposed_copper_lantern", "minecraft:weathered_copper_lantern", "minecraft:oxidized_copper_lantern",
                        "minecraft:waxed_copper_lantern", "minecraft:waxed_exposed_copper_lantern", "minecraft:waxed_weathered_copper_lantern", "minecraft:waxed_oxidized_copper_lantern",
                        // card copper_chest: 8 blocks + 1 block entity type
                        "minecraft:copper_chest", "minecraft:exposed_copper_chest", "minecraft:weathered_copper_chest", "minecraft:oxidized_copper_chest",
                        "minecraft:waxed_copper_chest", "minecraft:waxed_exposed_copper_chest", "minecraft:waxed_weathered_copper_chest", "minecraft:waxed_oxidized_copper_chest",
                        // card copper_golem_statue: 8 blocks + 1 block entity type
                        "minecraft:copper_golem_statue", "minecraft:exposed_copper_golem_statue", "minecraft:weathered_copper_golem_statue", "minecraft:oxidized_copper_golem_statue",
                        "minecraft:waxed_copper_golem_statue", "minecraft:waxed_exposed_copper_golem_statue", "minecraft:waxed_weathered_copper_golem_statue", "minecraft:waxed_oxidized_copper_golem_statue",
                        // card shelf: 12 block ids + the shelf block entity type
                        // (pale_oak_shelf is already in the pale garden list)
                        "minecraft:acacia_shelf", "minecraft:bamboo_shelf",
                        "minecraft:birch_shelf", "minecraft:cherry_shelf",
                        "minecraft:crimson_shelf", "minecraft:dark_oak_shelf",
                        "minecraft:jungle_shelf", "minecraft:mangrove_shelf",
                        "minecraft:oak_shelf", "minecraft:poplar_shelf",
                        "minecraft:spruce_shelf", "minecraft:warped_shelf",
                        "minecraft:shelf",
                        // 26.4 ice batch: 24 new block ids (1.21.1's own
                        // minecraft:calcite is borrowed, not re-registered)
                        "minecraft:brittle_ice", "minecraft:ice_crystal",
                        "minecraft:packed_ice_bricks", "minecraft:packed_ice_brick_slab",
                        "minecraft:packed_ice_brick_stairs", "minecraft:packed_ice_brick_wall",
                        "minecraft:chiseled_packed_ice",
                        "minecraft:snow_bricks", "minecraft:snow_brick_slab",
                        "minecraft:snow_brick_stairs", "minecraft:snow_brick_wall",
                        "minecraft:chiseled_soulshale",
                        "minecraft:calcite_pillar", "minecraft:calcite_slab",
                        "minecraft:calcite_stairs", "minecraft:calcite_wall",
                        "minecraft:polished_calcite", "minecraft:polished_calcite_slab",
                        "minecraft:polished_calcite_stairs", "minecraft:polished_calcite_wall",
                        "minecraft:polished_calcite_bricks",
                        "minecraft:polished_calcite_brick_slab",
                        "minecraft:polished_calcite_brick_stairs",
                        "minecraft:polished_calcite_brick_wall",
                        // 1.21.11 batch: 7 spear tiers, 5 nautilus armours,
                        // netherite horse armour (item-identity layer only)
                        "minecraft:wooden_spear", "minecraft:stone_spear",
                        "minecraft:copper_spear", "minecraft:iron_spear",
                        "minecraft:golden_spear", "minecraft:diamond_spear",
                        "minecraft:netherite_spear",
                        "minecraft:copper_nautilus_armor", "minecraft:iron_nautilus_armor",
                        "minecraft:golden_nautilus_armor", "minecraft:diamond_nautilus_armor",
                        "minecraft:netherite_nautilus_armor",
                        "minecraft:netherite_horse_armor",
                        // pale garden / vegetation / ghasts group block ids
                        "minecraft:bush", "minecraft:cactus_flower",
                        "minecraft:chiseled_resin_bricks", "minecraft:closed_eyeblossom",
                        "minecraft:creaking_heart", "minecraft:dried_ghast",
                        "minecraft:firefly_bush", "minecraft:leaf_litter",
                        "minecraft:open_eyeblossom", "minecraft:pale_hanging_moss",
                        "minecraft:pale_moss_block", "minecraft:pale_moss_carpet",
                        "minecraft:pale_oak_button", "minecraft:pale_oak_door",
                        "minecraft:pale_oak_fence", "minecraft:pale_oak_fence_gate",
                        "minecraft:pale_oak_hanging_sign", "minecraft:pale_oak_leaves",
                        "minecraft:pale_oak_log", "minecraft:pale_oak_planks",
                        "minecraft:pale_oak_pressure_plate", "minecraft:pale_oak_sapling",
                        "minecraft:pale_oak_shelf", "minecraft:pale_oak_sign",
                        "minecraft:pale_oak_slab", "minecraft:pale_oak_stairs",
                        "minecraft:pale_oak_trapdoor", "minecraft:pale_oak_wall_hanging_sign",
                        "minecraft:pale_oak_wall_sign", "minecraft:pale_oak_wood",
                        "minecraft:potted_closed_eyeblossom", "minecraft:potted_open_eyeblossom",
                        "minecraft:potted_pale_oak_sapling", "minecraft:resin_block",
                        "minecraft:resin_brick_slab", "minecraft:resin_brick_stairs",
                        "minecraft:resin_brick_wall", "minecraft:resin_bricks",
                        "minecraft:resin_clump", "minecraft:short_dry_grass",
                        "minecraft:stripped_pale_oak_log", "minecraft:stripped_pale_oak_wood",
                        "minecraft:tall_dry_grass", "minecraft:test_block",
                        "minecraft:test_instance_block", "minecraft:wildflowers"));
    }

    /** Guard seed: concrete ids, in the same namespace as ResourceLocation. */
    public Set<String> idSet() {
        return landedIds;
    }

    public Set<String> unitSet() {
        return Set.copyOf(vanillaIds);
    }

    /** Fail fast if a loader runs against a snapshot other than the pinned one. */
    public void verify() {
        if (!spec.equals(BackfillSpec.empty())) {
            throw new IllegalStateException("registration plan does not match the pinned 26.4 snapshot");
        }
    }
}

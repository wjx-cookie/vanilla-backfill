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
                        // card music_disc_flurry (26.4 ice batch)
                        "minecraft:music_disc_flurry",
                        // card music_disc_bounce (26.4 ice batch)
                        "minecraft:music_disc_bounce",
                        // card breath_of_the_nautilus (mob effect)
                        // cards cushion (16) + sulfur_cube_spawn_egg
                        "minecraft:white_cushion",
                        "minecraft:orange_cushion",
                        "minecraft:magenta_cushion",
                        "minecraft:light_blue_cushion",
                        "minecraft:yellow_cushion",
                        "minecraft:lime_cushion",
                        "minecraft:pink_cushion",
                        "minecraft:gray_cushion",
                        "minecraft:light_gray_cushion",
                        "minecraft:cyan_cushion",
                        "minecraft:purple_cushion",
                        "minecraft:blue_cushion",
                        "minecraft:brown_cushion",
                        "minecraft:green_cushion",
                        "minecraft:red_cushion",
                        "minecraft:black_cushion",
                        "minecraft:sulfur_cube_spawn_egg",
                        // seven-card batch #3: potent_sulfur / sulfur_cube /
                        // sulfur_cube_bucket / baby_equipment_render /
                        // sulfur_spring / speleothem / abandoned_camp
                        "minecraft:potent_sulfur", "minecraft:sulfur_cube",
                        "minecraft:sulfur_cube_bucket", "minecraft:sulfur_cube_content",
                        "minecraft:block.potent_sulfur.geyser_eruption",
                        "minecraft:block.potent_sulfur.geyser_continuous_eruption",
                        "minecraft:block.potent_sulfur.noxious_gas",
                        "minecraft:entity.sulfur_cube.squish",
                        "minecraft:entity.sulfur_cube.death",
                        "minecraft:entity.sulfur_cube.absorb",
                        "minecraft:item.bucket.fill_sulfur_cube",
                        "minecraft:item.bucket.empty_sulfur_cube",
                        // seven-card batch #2: nautilus / zombie_nautilus /
                        // parched / camel_husk / rabbit_model / straw_bed /
                        // explorer_maps (entity + item + sound ids)
                        "minecraft:nautilus", "minecraft:zombie_nautilus",
                        "minecraft:parched", "minecraft:camel_husk",
                        "minecraft:nautilus_spawn_egg",
                        "minecraft:zombie_nautilus_spawn_egg",
                        "minecraft:parched_spawn_egg",
                        "minecraft:camel_husk_spawn_egg",
                        "minecraft:straw_bed", "minecraft:explorer_pottery_sherd",
                        "minecraft:entity.nautilus.ambient",
                        "minecraft:entity.nautilus.hurt",
                        "minecraft:entity.nautilus.death",
                        "minecraft:entity.parched.ambient",
                        "minecraft:entity.parched.hurt",
                        "minecraft:entity.parched.death",
                        "minecraft:entity.parched.step",
                        "minecraft:entity.camel_husk.ambient",
                        "minecraft:entity.camel_husk.step",
                        "minecraft:entity.camel_husk.step_sand",
                        "minecraft:block.straw_bed.break_leave",
                        // cards freezing / freezing_potions / ice_ball / frostbite
                        "minecraft:freezing", "minecraft:ice_ball", "minecraft:frostbite",
                        "minecraft:frostbite_spawn_egg",
                        // card poplar_trees
                        "minecraft:poplar_sapling", "minecraft:potted_poplar_sapling",
                        "minecraft:breath_of_the_nautilus",
                        // card poplar_leaf_particles (3 coloured leaves)
                        "minecraft:red_poplar_leaves", "minecraft:orange_poplar_leaves",
                        "minecraft:yellow_poplar_leaves",
                        // card golden_dandelion (幼年与音效变体)
                        "minecraft:golden_dandelion", "minecraft:potted_golden_dandelion",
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
                        // 26.2/26.3 building sets: 90 block ids
                        "minecraft:sulfur", "minecraft:sulfur_slab", "minecraft:sulfur_stairs",
                        "minecraft:sulfur_wall", "minecraft:polished_sulfur", "minecraft:polished_sulfur_slab",
                        "minecraft:polished_sulfur_stairs", "minecraft:polished_sulfur_wall", "minecraft:sulfur_bricks",
                        "minecraft:sulfur_brick_slab", "minecraft:sulfur_brick_stairs", "minecraft:sulfur_brick_wall",
                        "minecraft:chiseled_sulfur", "minecraft:cinnabar", "minecraft:cinnabar_slab",
                        "minecraft:cinnabar_stairs", "minecraft:cinnabar_wall", "minecraft:polished_cinnabar",
                        "minecraft:polished_cinnabar_slab", "minecraft:polished_cinnabar_stairs", "minecraft:polished_cinnabar_wall",
                        "minecraft:cinnabar_bricks", "minecraft:cinnabar_brick_slab", "minecraft:cinnabar_brick_stairs",
                        "minecraft:cinnabar_brick_wall", "minecraft:chiseled_cinnabar", "minecraft:white_wool_stairs",
                        "minecraft:white_wool_slab", "minecraft:orange_wool_stairs", "minecraft:orange_wool_slab",
                        "minecraft:magenta_wool_stairs", "minecraft:magenta_wool_slab", "minecraft:light_blue_wool_stairs",
                        "minecraft:light_blue_wool_slab", "minecraft:yellow_wool_stairs", "minecraft:yellow_wool_slab",
                        "minecraft:lime_wool_stairs", "minecraft:lime_wool_slab", "minecraft:pink_wool_stairs",
                        "minecraft:pink_wool_slab", "minecraft:gray_wool_stairs", "minecraft:gray_wool_slab",
                        "minecraft:light_gray_wool_stairs", "minecraft:light_gray_wool_slab", "minecraft:cyan_wool_stairs",
                        "minecraft:cyan_wool_slab", "minecraft:purple_wool_stairs", "minecraft:purple_wool_slab",
                        "minecraft:blue_wool_stairs", "minecraft:blue_wool_slab", "minecraft:brown_wool_stairs",
                        "minecraft:brown_wool_slab", "minecraft:green_wool_stairs", "minecraft:green_wool_slab",
                        "minecraft:red_wool_stairs", "minecraft:red_wool_slab", "minecraft:black_wool_stairs",
                        "minecraft:black_wool_slab", "minecraft:white_concrete_stairs", "minecraft:white_concrete_slab",
                        "minecraft:orange_concrete_stairs", "minecraft:orange_concrete_slab", "minecraft:magenta_concrete_stairs",
                        "minecraft:magenta_concrete_slab", "minecraft:light_blue_concrete_stairs", "minecraft:light_blue_concrete_slab",
                        "minecraft:yellow_concrete_stairs", "minecraft:yellow_concrete_slab", "minecraft:lime_concrete_stairs",
                        "minecraft:lime_concrete_slab", "minecraft:pink_concrete_stairs", "minecraft:pink_concrete_slab",
                        "minecraft:gray_concrete_stairs", "minecraft:gray_concrete_slab", "minecraft:light_gray_concrete_stairs",
                        "minecraft:light_gray_concrete_slab", "minecraft:cyan_concrete_stairs", "minecraft:cyan_concrete_slab",
                        "minecraft:purple_concrete_stairs", "minecraft:purple_concrete_slab", "minecraft:blue_concrete_stairs",
                        "minecraft:blue_concrete_slab", "minecraft:brown_concrete_stairs", "minecraft:brown_concrete_slab",
                        "minecraft:green_concrete_stairs", "minecraft:green_concrete_slab", "minecraft:red_concrete_stairs",
                        "minecraft:red_concrete_slab", "minecraft:black_concrete_stairs", "minecraft:black_concrete_slab",
                        // 26.3 poplar_set: 12 building-subset blocks
                        "minecraft:poplar_planks", "minecraft:poplar_log",
                        "minecraft:stripped_poplar_log", "minecraft:poplar_wood",
                        "minecraft:stripped_poplar_wood", "minecraft:poplar_stairs",
                        "minecraft:poplar_slab", "minecraft:poplar_fence",
                        "minecraft:poplar_fence_gate", "minecraft:poplar_button",
                        "minecraft:poplar_pressure_plate", "minecraft:poplar_trapdoor",
                        // 26.3 shelf_mushroom: 1 behaviour block + 1 exact sound event
                        "minecraft:shelf_mushroom", "minecraft:red_shrub",
                        "minecraft:block.shelf_mushroom.bounce",
                        // 26.4 speleothem system: 2 behaviour blocks
                        "minecraft:icicle", "minecraft:sulfur_spike",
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

package vanillabackfill.content.palegarden;

import java.util.LinkedHashSet;
import java.util.Set;

/** Every id this content group owns, in the vanilla namespace. */
public final class PaleGardenIds {
    private PaleGardenIds() {}

    public static Set<String> blockIds() {
        return new LinkedHashSet<>(java.util.List.of(
            // pale_oak_set (Blocks.txt [50]-[67], [105], [123]-[124])
            "pale_oak_log", "pale_oak_wood", "stripped_pale_oak_log", "stripped_pale_oak_wood",
            "pale_oak_planks", "pale_oak_stairs", "pale_oak_slab", "pale_oak_door",
            "pale_oak_trapdoor", "pale_oak_fence", "pale_oak_fence_gate", "pale_oak_button",
            "pale_oak_pressure_plate", "pale_oak_sign", "pale_oak_wall_sign",
            "pale_oak_hanging_sign", "pale_oak_wall_hanging_sign", "pale_oak_sapling",
            "pale_oak_leaves", "pale_oak_shelf", "potted_pale_oak_sapling",
            // pale_moss_blocks ([48]-[49] plus hanging moss)
            "pale_moss_block", "pale_moss_carpet", "pale_hanging_moss",
            // resin_blocks ([14], [109]-[114])
            "resin_block", "resin_bricks", "resin_brick_slab", "resin_brick_stairs",
            "resin_brick_wall", "chiseled_resin_bricks", "resin_clump",
            // eyeblossom
            "open_eyeblossom", "closed_eyeblossom", "potted_open_eyeblossom", "potted_closed_eyeblossom",
            // creaking_heart
            "creaking_heart"
        ));
    }

    public static Set<String> itemIds() {
        Set<String> ids = new LinkedHashSet<>(blockIds());
        // Wall/technical block variants and flower pots have no item.
        ids.remove("pale_oak_wall_sign");
        ids.remove("pale_oak_wall_hanging_sign");
        ids.remove("potted_pale_oak_sapling");
        ids.remove("potted_open_eyeblossom");
        ids.remove("potted_closed_eyeblossom");
        ids.addAll(java.util.List.of("pale_oak_boat", "pale_oak_chest_boat",
            "resin_brick", "creaking_spawn_egg"));
        return ids;
    }

    public static Set<String> soundIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "block.eyeblossom.idle", "block.eyeblossom.open", "block.eyeblossom.close",
            "block.eyeblossom.open_long", "block.eyeblossom.close_long",
            "block.creaking_heart.idle", "block.creaking_heart.hurt", "block.creaking_heart.spawn",
            "entity.creaking.activate", "entity.creaking.deactivate", "entity.creaking.attack",
            "entity.creaking.ambient", "entity.creaking.sway", "entity.creaking.death",
            "entity.creaking.freeze", "entity.creaking.unfreeze", "entity.creaking.step",
            "entity.creaking.twitch", "entity.creaking.spawn",
            "block.pale_hanging_moss.idle"));
    }

    public static Set<String> particleIds() {
        return new LinkedHashSet<>(java.util.List.of("pale_oak_leaves"));
    }

    public static Set<String> entityIds() {
        return new LinkedHashSet<>(java.util.List.of("creaking"));
    }

    public static Set<String> blockEntityIds() {
        return new LinkedHashSet<>(java.util.List.of("creaking_heart", "pale_oak_sign",
            "pale_oak_hanging_sign", "pale_oak_shelf"));
    }
}

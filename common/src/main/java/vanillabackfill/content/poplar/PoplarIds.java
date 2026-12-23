package vanillabackfill.content.poplar;

import java.util.LinkedHashSet;
import java.util.Set;

/** Card poplar_set, building subset only. Verified against the pinned 26.4
 *  Blocks.java registration lines (206, 333, 485, 538, 606, 674, 1932,
 *  2294, 2818, 3001, 3223, 3343, 3443) against 1.21.1 native carriers.
 *
 *  The three coloured leaves are now landed by card poplar_leaf_particles
 *  (PoplarLeavesBlock + PoplarParticles); poplar_sapling /
 *  potted_poplar_sapling by card poplar_trees (TreeGrower + injected
 *  configured features). Deliberately NOT listed: signs/hanging signs
 *  (need the poplar sign item + atlas),
 *  and poplar_shelf (covered by the copper-age shelf card). Those are
 *  explicit gaps in docs/known_diffs.md; listing an id here makes the
 *  injector pull its 26.4 assets, so an unlanded id must never appear. */
public final class PoplarIds {
    private PoplarIds() {}

    public static Set<String> blockIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "poplar_planks",
            "poplar_log",
            "stripped_poplar_log",
            "poplar_wood",
            "stripped_poplar_wood",
            "poplar_stairs",
            "poplar_slab",
            "poplar_fence",
            "poplar_fence_gate",
            "poplar_button",
            "poplar_pressure_plate",
            "poplar_trapdoor",
            // card shelf_mushroom (behaviour card, landed separately)
            "shelf_mushroom",
            "red_shrub",
            // card poplar_leaf_particles (26.4 Blocks.java:735-764)
            "red_poplar_leaves", "orange_poplar_leaves", "yellow_poplar_leaves",
            // card poplar_trees (26.4 Blocks.java:333-342, :2754)
            "poplar_sapling", "potted_poplar_sapling"
        ));
    }

    /** Exact 26.4 sound event for card shelf_mushroom. Registry entry
     *  minecraft:block.shelf_mushroom.bounce (added 26.3-snapshot-1, subtitle
     *  subtitles.block.shelf_mushroom.bounce, 5 bounce ogg variants). The
     *  exact-audio gate in sound_gate.py keeps this key and its ogg files. */
    public static Set<String> soundIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "block.shelf_mushroom.bounce"
        ));
    }

    /** 26.4 ParticleTypes: three coloured poplar leaf particles. */
    public static Set<String> particleIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "red_poplar_leaves", "orange_poplar_leaves", "yellow_poplar_leaves",
            // card poplar_trees (26.4 Blocks.java:333-342, :2754)
            "poplar_sapling", "potted_poplar_sapling"
        ));
    }

    /** Every landed poplar block has a BlockItem with the same id. */
    public static Set<String> itemIds() {
        return blockIds();
    }
}

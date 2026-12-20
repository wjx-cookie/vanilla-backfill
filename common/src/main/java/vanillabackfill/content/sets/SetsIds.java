package vanillabackfill.content.sets;

import java.util.LinkedHashSet;
import java.util.Set;

/** Every id the 26.2 sulfur/cinnabar and 26.3 dyed stairs/slabs building
 *  sets own, in the vanilla namespace. The injector reads blockIds() to
 *  select 26.4 assets/data for landed cards only.
 *
 *  Landed: sulfur_block_set (13), cinnabar_block_set (13),
 *  wool_stairs_slabs (32), concrete_stairs_slabs (32) = 90 blocks.
 *  potent_sulfur and sulfur_spike are separate behaviour cards and are
 *  deliberately NOT listed here: the injector explicitly excludes their
 *  assets so the "sulfur" id-prefix overlap cannot pull them in.
 *  No soundIds(): this group registers no exact 26.4 sound events. */
public final class SetsIds {
    private SetsIds() {}

    public static Set<String> blockIds() {
        return new LinkedHashSet<>(java.util.List.of(
            // ---- card sulfur_block_set
            "sulfur",
            "sulfur_slab",
            "sulfur_stairs",
            "sulfur_wall",
            "polished_sulfur",
            "polished_sulfur_slab",
            "polished_sulfur_stairs",
            "polished_sulfur_wall",
            "sulfur_bricks",
            "sulfur_brick_slab",
            "sulfur_brick_stairs",
            "sulfur_brick_wall",
            "chiseled_sulfur",
            // ---- card cinnabar_block_set
            "cinnabar",
            "cinnabar_slab",
            "cinnabar_stairs",
            "cinnabar_wall",
            "polished_cinnabar",
            "polished_cinnabar_slab",
            "polished_cinnabar_stairs",
            "polished_cinnabar_wall",
            "cinnabar_bricks",
            "cinnabar_brick_slab",
            "cinnabar_brick_stairs",
            "cinnabar_brick_wall",
            "chiseled_cinnabar",
            // ---- card wool_stairs_slabs
            "white_wool_stairs",
            "white_wool_slab",
            "orange_wool_stairs",
            "orange_wool_slab",
            "magenta_wool_stairs",
            "magenta_wool_slab",
            "light_blue_wool_stairs",
            "light_blue_wool_slab",
            "yellow_wool_stairs",
            "yellow_wool_slab",
            "lime_wool_stairs",
            "lime_wool_slab",
            "pink_wool_stairs",
            "pink_wool_slab",
            "gray_wool_stairs",
            "gray_wool_slab",
            "light_gray_wool_stairs",
            "light_gray_wool_slab",
            "cyan_wool_stairs",
            "cyan_wool_slab",
            "purple_wool_stairs",
            "purple_wool_slab",
            "blue_wool_stairs",
            "blue_wool_slab",
            "brown_wool_stairs",
            "brown_wool_slab",
            "green_wool_stairs",
            "green_wool_slab",
            "red_wool_stairs",
            "red_wool_slab",
            "black_wool_stairs",
            "black_wool_slab",
            // ---- card concrete_stairs_slabs
            "white_concrete_stairs",
            "white_concrete_slab",
            "orange_concrete_stairs",
            "orange_concrete_slab",
            "magenta_concrete_stairs",
            "magenta_concrete_slab",
            "light_blue_concrete_stairs",
            "light_blue_concrete_slab",
            "yellow_concrete_stairs",
            "yellow_concrete_slab",
            "lime_concrete_stairs",
            "lime_concrete_slab",
            "pink_concrete_stairs",
            "pink_concrete_slab",
            "gray_concrete_stairs",
            "gray_concrete_slab",
            "light_gray_concrete_stairs",
            "light_gray_concrete_slab",
            "cyan_concrete_stairs",
            "cyan_concrete_slab",
            "purple_concrete_stairs",
            "purple_concrete_slab",
            "blue_concrete_stairs",
            "blue_concrete_slab",
            "brown_concrete_stairs",
            "brown_concrete_slab",
            "green_concrete_stairs",
            "green_concrete_slab",
            "red_concrete_stairs",
            "red_concrete_slab",
            "black_concrete_stairs",
            "black_concrete_slab"
        ));
    }
}

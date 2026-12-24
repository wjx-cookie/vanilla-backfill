package vanillabackfill.content.sulfur;

import java.util.LinkedHashSet;
import java.util.Set;

/** Cards potent_sulfur, sulfur_cube, sulfur_cube_bucket: the ids this batch
 *  owns in the vanilla namespace. Exact 26.4 values, pinned by
 *  verify_backfill.py's 5o axis against the 26.4 client jar. */
public final class SulfurIds {
    private SulfurIds() {}

    public static Set<String> blockIds() {
        return Set.of("potent_sulfur");
    }

    public static Set<String> itemIds() {
        return Set.of("sulfur_cube_bucket");
    }

    public static Set<String> entityIds() {
        return Set.of("sulfur_cube");
    }

    /** 26.4 SulfurCubeArchetypes / data/minecraft/sulfur_cube_archetype/*.json
     *  (13 exact ids, in jar order). */
    public static Set<String> archetypeIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "bouncy", "cold", "explosive", "fast_flat", "fast_sliding",
            "high_resistance", "hot", "light", "regular", "slow_bouncy",
            "slow_flat", "slow_sliding", "sticky"));
    }

    /** Exact 26.4 sound ids used by the three behaviour chains. No 1.21.1
     *  lookalike is substituted (sound_gate.py hard gate). */
    public static Set<String> soundIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "block.potent_sulfur.geyser_eruption",
            "block.potent_sulfur.geyser_continuous_eruption",
            "block.potent_sulfur.noxious_gas",
            "entity.sulfur_cube.squish", "entity.sulfur_cube.death",
            "entity.sulfur_cube.absorb",
            "item.bucket.fill_sulfur_cube", "item.bucket.empty_sulfur_cube"));
    }
}

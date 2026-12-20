package vanillabackfill.content.vegetation;

import java.util.LinkedHashSet;
import java.util.Set;

/** Every id this content group owns, in the vanilla namespace. The injector
 *  reads blockIds() to select 26.4 assets/data for landed cards only, and
 *  soundIds() for the exact-audio hard gate. */
public final class VegetationIds {
    private VegetationIds() {}

    public static Set<String> blockIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "bush",
            "leaf_litter", "wildflowers", "short_dry_grass", "tall_dry_grass",
            "cactus_flower", "firefly_bush"
        ));
    }

    /** Exact 26.4 sound event ids this group registers (SoundEvents.java). */
    public static Set<String> soundIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "block.dry_grass.ambient",
            "block.firefly_bush.idle"
        ));
    }
}

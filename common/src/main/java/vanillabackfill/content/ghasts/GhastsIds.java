package vanillabackfill.content.ghasts;

import java.util.LinkedHashSet;
import java.util.Set;

/** Every id this content group owns, in the vanilla namespace. The injector
 *  reads blockIds() to select 26.4 assets/data for landed cards only, and
 *  soundIds() for the exact-audio hard gate. */
public final class GhastsIds {
    private GhastsIds() {}

    public static Set<String> blockIds() {
        return new LinkedHashSet<>(java.util.List.of("dried_ghast"));
    }

    /** Exact 26.4 sound event ids this group registers.
     *  Verified against 26.4 SoundEvents.java: 5 block.dried_ghast.*,
     *  entity.ghastling.spawn + ambient/death/hurt, and
     *  entity.happy_ghast.ambient/death/hurt, and the two
     *  harness_goggles sounds used by addPassenger/removePassenger;
     *  all 14 are absent from 1.21.1. */
    public static Set<String> soundIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "block.dried_ghast.ambient",
            "block.dried_ghast.ambient_water",
            "block.dried_ghast.place",
            "block.dried_ghast.place_in_water",
            "block.dried_ghast.transition",
            "entity.ghastling.spawn",
            "entity.ghastling.ambient",
            "entity.ghastling.death",
            "entity.ghastling.hurt",
            "entity.happy_ghast.ambient",
            "entity.happy_ghast.death",
            "entity.happy_ghast.hurt",
            "entity.happy_ghast.harness_goggles_down",
            "entity.happy_ghast.harness_goggles_up"
        ));
    }
}

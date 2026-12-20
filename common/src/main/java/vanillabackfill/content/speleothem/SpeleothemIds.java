package vanillabackfill.content.speleothem;

import java.util.LinkedHashSet;
import java.util.Set;

/** Ids the 26.4 speleothem system owns. The injector reads blockIds() to
 *  select 26.4 assets/data for landed cards only, and soundIds() for the
 *  exact-audio hard gate.
 *
 *  Landed: icicle and sulfur_spike, both as behaviour cards on the native
 *  1.21.1 Fallable / PointedDripstone-style carrier. pointed_dripstone is
 *  1.21.1's own block and is NOT re-registered; it only appears in the
 *  injected minecraft:speleothems tag. */
public final class SpeleothemIds {
    private SpeleothemIds() {}

    public static Set<String> blockIds() {
        return new LinkedHashSet<>(java.util.List.of("icicle", "sulfur_spike"));
    }

    /** 26.4 SoundEvents.java:1358 ICICLE_LAND and :1095 SULFUR_SPIKE_LAND.
     *  Both replace levelEvent ids (1055/1052) that 1.21.1 cannot map. */
    public static Set<String> soundIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "block.icicle.land", "block.sulfur_spike.land"
        ));
    }
}

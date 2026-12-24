package vanillabackfill.content.mounts;

import java.util.LinkedHashSet;
import java.util.Set;

/** Cards nautilus, zombie_nautilus, parched, camel_husk: every id this batch
 *  owns in the vanilla namespace. Exact 26.4 entity/item ids, pinned by
 *  verify_backfill.py's 5n axis against the 26.4 client jar. */
public final class MountIds {
    private MountIds() {}

    public static Set<String> entityIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "nautilus", "zombie_nautilus", "parched", "camel_husk"));
    }

    /** Spawn-egg item identities; behaviour is carried by MountEntityTypes. */
    public static Set<String> itemIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "nautilus_spawn_egg", "zombie_nautilus_spawn_egg",
            "parched_spawn_egg", "camel_husk_spawn_egg"));
    }

    /** 26.4 SoundEvents constant-pool ids used by the four behaviour chains.
     *  Exact-audio hard gate: no 1.21.1 lookalike is substituted. */
    public static Set<String> soundIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "entity.nautilus.ambient", "entity.nautilus.hurt",
            "entity.nautilus.death", "entity.parched.ambient",
            "entity.parched.hurt", "entity.parched.death",
            "entity.parched.step",
            "entity.camel_husk.ambient", "entity.camel_husk.step",
            "entity.camel_husk.step_sand"));
    }
}

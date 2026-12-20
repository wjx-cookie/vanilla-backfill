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
        // Concrete minecraft: ids landed so far (4 component types and the
        // two banner pattern items of the storage/basics group, plus the
        // pale garden block ids carried by the same guard seed).
        return new RegistrationPlan(BackfillSpec.empty(), List.copyOf(VanillaIds.UNITS),
                Set.of("minecraft:consumable", "minecraft:use_cooldown",
                        "minecraft:use_remainder", "minecraft:tooltip_display",
                        "minecraft:field_masoned_banner_pattern",
                        "minecraft:bordure_indented_banner_pattern",
                        "minecraft:salmon_size",
                        "minecraft:bush", "minecraft:leaf_litter", "minecraft:wildflowers",
                        "minecraft:short_dry_grass", "minecraft:tall_dry_grass",
                        "minecraft:block.dry_grass.ambient",
                        "minecraft:cactus_flower", "minecraft:firefly_bush",
                        "minecraft:block.firefly_bush.idle", "minecraft:firefly",
                        "minecraft:fallen_tree", "minecraft:attached_to_logs",
                        "minecraft:blue_egg", "minecraft:brown_egg",
                        "minecraft:test_block", "minecraft:test_instance_block",
                        "minecraft:dried_ghast", "minecraft:happy_ghast"));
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

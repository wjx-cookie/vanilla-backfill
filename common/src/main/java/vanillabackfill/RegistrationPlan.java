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
        return new RegistrationPlan(BackfillSpec.empty(), List.copyOf(VanillaIds.UNITS), LandedIds.NAMESPACED);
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
        if (!spec.equals(BackfillSpec.empty()) || landedIds.isEmpty()) {
            throw new IllegalStateException("registration plan does not match the pinned 26.4 snapshot");
        }
    }
}

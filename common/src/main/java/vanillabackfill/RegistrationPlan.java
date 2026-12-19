package vanillabackfill;

import java.util.List;
import java.util.Set;

/** Immutable registration plan derived from the pinned 26.4 reference spec. */
public record RegistrationPlan(BackfillSpec spec, List<String> vanillaIds) {
    public RegistrationPlan {
        vanillaIds = List.copyOf(vanillaIds);
    }

    public static RegistrationPlan empty() {
        return new RegistrationPlan(BackfillSpec.empty(), List.of());
    }

    /** The plan actually handed to each loader entrypoint. */
    public static RegistrationPlan current() {
        return new RegistrationPlan(BackfillSpec.empty(), List.copyOf(VanillaIds.UNITS));
    }

    public Set<String> idSet() {
        return Set.copyOf(vanillaIds);
    }
}

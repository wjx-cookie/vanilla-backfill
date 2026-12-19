package vanillabackfill;

import java.util.List;

/** Immutable registration plan derived from the reference spec. Empty in this skeleton. */
public record RegistrationPlan(BackfillSpec spec, List<String> vanillaIds) {
    public RegistrationPlan {
        vanillaIds = List.copyOf(vanillaIds);
    }
    public static RegistrationPlan empty() {
        return new RegistrationPlan(BackfillSpec.empty(), List.of());
    }
}

package vanillabackfill.neoforge;

import net.neoforged.fml.common.Mod;
import vanillabackfill.PlatformBridge;
import vanillabackfill.RegistrationPlan;

/** NeoForge adapter. Content registration is intentionally empty in this skeleton. */
@Mod("backfill")
public final class BackfillNeoForge implements PlatformBridge {
    public BackfillNeoForge() {
        register(RegistrationPlan.empty());
    }

    @Override
    public void register(RegistrationPlan plan) {
        // Content units are added here once each is implemented against the
        // pinned 26.4 reference sources.
    }
}

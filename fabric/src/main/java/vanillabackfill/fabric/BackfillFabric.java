package vanillabackfill.fabric;

import net.fabricmc.api.ModInitializer;
import vanillabackfill.PlatformBridge;
import vanillabackfill.RegistrationPlan;

/** Fabric adapter. Content registration is intentionally empty in this skeleton. */
public final class BackfillFabric implements ModInitializer, PlatformBridge {
    @Override
    public void onInitialize() {
        register(RegistrationPlan.empty());
    }

    @Override
    public void register(RegistrationPlan plan) {
        // Content units are added here once each is implemented against the
        // pinned 26.4 reference sources.
    }
}

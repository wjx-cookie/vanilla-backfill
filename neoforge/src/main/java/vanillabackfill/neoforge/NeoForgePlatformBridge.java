package vanillabackfill.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import vanillabackfill.PlatformBridge;
import vanillabackfill.RegistrationPlan;

/**
 * ServiceLoader-visible bridge. Deliberately NOT the @Mod class: ServiceLoader
 * requires a public no-arg constructor, while FML constructs the @Mod class
 * with an injected IEventBus. Keeping the two apart avoids a
 * ServiceConfigurationError at mod construction time.
 */
public final class NeoForgePlatformBridge implements PlatformBridge {

    public NeoForgePlatformBridge() {}

    @Override
    public String loaderId() {
        return "neoforge";
    }

    @Override
    public boolean dedicatedServer() {
        return FMLEnvironment.dist == Dist.DEDICATED_SERVER;
    }

    @Override
    public void register(RegistrationPlan plan) {
        plan.verify();
        // Registration is driven by RegisterEvent in BackfillNeoForge; the
        // bridge carries loader identity, side and the pinned plan.
    }
}

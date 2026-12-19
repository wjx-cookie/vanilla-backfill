package vanillabackfill.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import vanillabackfill.BackfillBootstrap;
import vanillabackfill.PlatformBridge;
import vanillabackfill.RegistrationPlan;

/** NeoForge adapter: entrypoint plus loader-specific environment detection. */
@Mod("backfill")
public final class BackfillNeoForge implements PlatformBridge {
    public BackfillNeoForge() {
        BackfillBootstrap.init();
    }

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
        // Server lifecycle hooks are attached here as support layers land.
    }
}

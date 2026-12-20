package vanillabackfill.fabric;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import vanillabackfill.BackfillBootstrap;
import vanillabackfill.PlatformBridge;
import vanillabackfill.RegistrationPlan;
import vanillabackfill.content.BackfillContent;

/** Fabric adapter: onInitialize is the standard registration window. */
public final class BackfillFabric implements ModInitializer, PlatformBridge {
    @Override
    public void onInitialize() {
        BackfillBootstrap.init();
    }

    @Override
    public String loaderId() {
        return "fabric";
    }

    @Override
    public boolean dedicatedServer() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER;
    }

    @Override
    public void register(RegistrationPlan plan) {
        plan.verify();
        BackfillContent.bootstrap();
        ServerLifecycleEvents.SERVER_STARTING.register(server -> BackfillBootstrap.onServerStarting());
    }
}

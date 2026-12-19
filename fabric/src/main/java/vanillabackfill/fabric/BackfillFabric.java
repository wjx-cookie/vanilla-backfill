package vanillabackfill.fabric;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import vanillabackfill.BackfillBootstrap;
import vanillabackfill.BackfillCommands;
import vanillabackfill.PlatformBridge;
import vanillabackfill.RegistrationPlan;

/** Fabric adapter: entrypoint plus the loader-specific server lifecycle hook. */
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
        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> BackfillCommands.register(dispatcher));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> BackfillBootstrap.onServerStarting());
    }
}

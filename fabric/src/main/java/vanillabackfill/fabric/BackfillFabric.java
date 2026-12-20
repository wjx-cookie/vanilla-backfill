package vanillabackfill.fabric;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import vanillabackfill.BackfillBootstrap;
import vanillabackfill.PlatformBridge;
import vanillabackfill.RegistrationPlan;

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
        vanillabackfill.content.PaleGarden.register();
        vanillabackfill.content.StorageBasics.register();
        vanillabackfill.content.Vegetation.register();
        vanillabackfill.content.Ghasts.register();
        vanillabackfill.content.CopperAge.register();
        vanillabackfill.content.Mayhem.register();
        vanillabackfill.content.Frost.register();
        vanillabackfill.content.ContentSets.register();
        vanillabackfill.content.Speleothems.register();
        FabricDefaultAttributeRegistry.register(
                vanillabackfill.content.palegarden.PaleGardenEntityTypes.CREAKING,
                vanillabackfill.content.palegarden.CreakingMob.createAttributes());
        FabricDefaultAttributeRegistry.register(
                vanillabackfill.content.ghasts.GhastsEntityTypes.HAPPY_GHAST,
                vanillabackfill.content.ghasts.HappyGhast.createAttributes());
        FabricDefaultAttributeRegistry.register(
                vanillabackfill.content.copper.CopperEntityTypes.COPPER_GOLEM,
                vanillabackfill.content.copper.CopperGolem.createAttributes());
        ServerLifecycleEvents.SERVER_STARTING.register(server -> BackfillBootstrap.onServerStarting());
    }
}

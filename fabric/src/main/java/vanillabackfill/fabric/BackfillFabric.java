package vanillabackfill.fabric;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import vanillabackfill.BackfillBootstrap;
import vanillabackfill.CreativeTabPlacements;
import vanillabackfill.PlatformBridge;
import vanillabackfill.RegistrationPlan;

/** Fabric adapter: onInitialize is the standard registration window. */
public final class BackfillFabric implements ModInitializer, PlatformBridge {
    @Override
    public void onInitialize() {
        BackfillBootstrap.init();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            vanillabackfill.content.boundary.PostEffectCommands.register(dispatcher);
            vanillabackfill.content.system.ComputeCommands.register(dispatcher);
            vanillabackfill.content.system.EnvironmentAttributeSystem.registerCommand(dispatcher);
        });
        registerCreativeTabs();
    }

    /** Fabric's ItemGroupEvents is the supported window for adding landed
     *  items to the 1.21.1 vanilla tabs. The placements replay the pinned
     *  26.4 CreativeModeTabs sequence, anchor by anchor, in order. */
    private void registerCreativeTabs() {
        for (String tab : CreativeTabPlacements.tabKeys()) {
            ResourceKey<CreativeModeTab> key = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
                    ResourceLocation.withDefaultNamespace(tab));
            ItemGroupEvents.modifyEntriesEvent(key).register(entries -> {
                for (CreativeTabPlacements.Placement p : CreativeTabPlacements.placements()) {
                    if (!p.tab().equals(tab)) continue;
                    Item item = item(p.id());
                    if (p.anchor() == null) {
                        entries.accept(item);
                    } else {
                        entries.addAfter(item(p.anchor()), item);
                    }
                }
            });
        }
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(id));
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
        vanillabackfill.content.Juvenile.register();
        vanillabackfill.content.Extras.register();
        vanillabackfill.content.Mounts.register();
        vanillabackfill.content.Sulfurs.register();
        vanillabackfill.content.SpearRiders.register();
        vanillabackfill.content.worldgen.SulfurFeatures.register();
        vanillabackfill.content.system.EnvironmentAttributeLoot.register();
        PayloadTypeRegistry.playS2C().register(
                vanillabackfill.content.system.PostEffectSyncPayload.TYPE,
                vanillabackfill.content.system.PostEffectSyncPayload.CODEC);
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

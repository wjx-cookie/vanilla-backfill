package vanillabackfill.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import vanillabackfill.BackfillBootstrap;
import vanillabackfill.CreativeTabPlacements;
import vanillabackfill.content.PaleGarden;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * NeoForge adapter. Registration happens on RegisterEvent (one event per
 * built-in registry), which is the loader's supported lifecycle window;
 * registering directly from the mod constructor would hit a frozen registry.
 */
@Mod("backfill")
public final class BackfillNeoForge {

    public BackfillNeoForge(IEventBus modBus) {
        BackfillBootstrap.init();
        modBus.addListener(RegisterEvent.class, this::onRegister);
        modBus.addListener(EntityAttributeCreationEvent.class, this::onAttributes);
        modBus.addListener(BuildCreativeModeTabContentsEvent.class, this::onCreativeTab);
        modBus.addListener(RegisterPayloadHandlersEvent.class, this::onPayloads);
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, this::onCommands);
    }

    /** NeoForge's native custom-payload registration (which also installs
     *  the StreamCodec into the clientbound packet decoder). */
    private void onPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("backfill").versioned("1").playToClient(
                vanillabackfill.content.system.PostEffectSyncPayload.TYPE,
                vanillabackfill.content.system.PostEffectSyncPayload.CODEC,
                (payload, ctx) -> vanillabackfill.content.system.PostEffectClientState
                        .apply(payload.effects()));
    }

    /** NeoForge's BuildCreativeModeTabContentsEvent is the supported window
     *  for adding landed items to the 1.21.1 vanilla tabs. Replay the pinned
     *  26.4 CreativeModeTabs sequence in order, anchor by anchor. */
    private void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        String tab = event.getTabKey().location().getPath();
        for (CreativeTabPlacements.Placement p : CreativeTabPlacements.placements()) {
            if (!p.tab().equals(tab)) continue;
            ItemStack stack = new ItemStack(item(p.id()));
            CreativeModeTab.TabVisibility visibility = CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS;
            if (p.anchor() == null) {
                event.accept(stack, visibility);
            } else {
                event.insertAfter(new ItemStack(item(p.anchor())), stack, visibility);
            }
        }
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(id));
    }

    /** 1.21.1's RegisterCommandsEvent is the native command-dispatcher
     *  window; the /posteffect tree is registered in it. */
    private void onCommands(RegisterCommandsEvent event) {
        vanillabackfill.content.boundary.PostEffectCommands.register(event.getDispatcher());
        vanillabackfill.content.system.ComputeCommands.register(event.getDispatcher());
        vanillabackfill.content.system.EnvironmentAttributeSystem.registerCommand(event.getDispatcher());
    }

    private void onAttributes(EntityAttributeCreationEvent event) {
        event.put(vanillabackfill.content.palegarden.PaleGardenEntityTypes.CREAKING,
                vanillabackfill.content.palegarden.CreakingMob.createAttributes().build());
        event.put(vanillabackfill.content.ghasts.GhastsEntityTypes.HAPPY_GHAST,
                vanillabackfill.content.ghasts.HappyGhast.createAttributes().build());
        event.put(vanillabackfill.content.copper.CopperEntityTypes.COPPER_GOLEM,
                vanillabackfill.content.copper.CopperGolem.createAttributes().build());
    }

    private void onRegister(RegisterEvent event) {
        // RegisterEvent fires once per built-in registry; land the group's
        // registrations in the matching window, never in the mod constructor.
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.DATA_COMPONENT_TYPE) {
            vanillabackfill.content.StorageBasics.registerComponents();
            vanillabackfill.content.sulfur.SulfurRegistries.registerComponents();
            vanillabackfill.content.spearrider.SpearRiderMemories.registerComponent();
        }
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.MEMORY_MODULE_TYPE) {
            vanillabackfill.content.spearrider.SpearRiderMemories.registerMemories();
        }
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.LOOT_CONDITION_TYPE
                || event.getRegistryKey() == net.minecraft.core.registries.Registries.LOOT_NUMBER_PROVIDER_TYPE) {
            vanillabackfill.content.system.EnvironmentAttributeLoot.register();
        }
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.FEATURE) {
            vanillabackfill.content.worldgen.SulfurFeatures.register();
        }
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.SOUND_EVENT) {
            vanillabackfill.content.vegetation.VegetationSounds.register();
            vanillabackfill.content.ghasts.GhastsSounds.register();
            vanillabackfill.content.CopperAge.registerSounds();
            vanillabackfill.content.Frost.registerSounds();
            vanillabackfill.content.mounts.MountSounds.register();
            vanillabackfill.content.sulfur.SulfurRegistries.registerSounds();
            vanillabackfill.content.Speleothems.registerSounds();
            vanillabackfill.content.Juvenile.registerSounds();
        }
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.MOB_EFFECT) {
            vanillabackfill.content.Mayhem.registerEffects();
            vanillabackfill.content.Frost.registerEffects();
        }
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.PARTICLE_TYPE) {
            vanillabackfill.content.Frost.registerParticles();
        }
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.POTION) {
            vanillabackfill.content.Frost.registerPotions();
        }
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.ARMOR_MATERIAL) {
            // CopperArmorMaterial.touch() is idempotent; whichever window
            // fires first creates the holder, the other reuses it.
            vanillabackfill.content.copper.CopperArmorMaterial.touch();
        }
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.ENTITY_TYPE) {
            vanillabackfill.content.ghasts.GhastsEntityTypes.register();
            vanillabackfill.content.Frost.registerEntityTypes();
            vanillabackfill.content.mounts.MountEntityTypes.register();
            vanillabackfill.content.sulfur.SulfurRegistries.registerEntityTypes();
            vanillabackfill.content.CopperAge.registerEntityTypeIds();
        }
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.FEATURE) {
            vanillabackfill.content.Vegetation.registerFeatures();
        }
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.BLOCK) {
            vanillabackfill.content.Vegetation.registerBlocks();
            vanillabackfill.content.vegetation.TestBlocks.registerBlocks();
            vanillabackfill.content.Ghasts.registerBlocks();
            vanillabackfill.content.CopperAge.registerBlocks();
            vanillabackfill.content.Frost.registerBlocks();
            vanillabackfill.content.ContentSets.registerBlocks();
            vanillabackfill.content.Speleothems.registerBlocks();
            vanillabackfill.content.Juvenile.registerBlocks();
            vanillabackfill.content.sulfur.SulfurRegistries.registerBlocks();
        }
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.ITEM) {
            vanillabackfill.content.mounts.MountItems.register();
            vanillabackfill.content.sulfur.SulfurRegistries.registerItems();
            PaleGarden.register();
            vanillabackfill.content.StorageBasics.registerItems();
            vanillabackfill.content.Vegetation.registerItems();
            vanillabackfill.content.vegetation.VegetationEggs.register();
            vanillabackfill.content.vegetation.TestBlocks.registerItems();
            vanillabackfill.content.Ghasts.registerItems();
            vanillabackfill.content.CopperAge.registerItems();
            vanillabackfill.content.Mayhem.registerItems();
            vanillabackfill.content.Frost.registerItems();
            vanillabackfill.content.ContentSets.registerItems();
            vanillabackfill.content.Speleothems.registerItems();
            vanillabackfill.content.Juvenile.registerItems();
            vanillabackfill.content.Extras.register();
            vanillabackfill.content.Frost.registerPotions();
        }
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE) {
            vanillabackfill.content.vegetation.TestBlocks.registerEntityTypes();
            vanillabackfill.content.CopperAge.registerEntityTypes();
            vanillabackfill.content.sulfur.SulfurRegistries.registerBlockEntityTypes();
        }
        vanillabackfill.content.StorageBasics.registerTypes();
        vanillabackfill.content.vegetation.VegetationPredicates.register();
        // Fabric calls this through Vegetation.register(); RegisterEvent has
        // no PARTICLE_TYPE window wired above, so land it here. Idempotent.
        vanillabackfill.content.vegetation.VegetationParticles.register();
        vanillabackfill.content.Juvenile.registerParticles();
        vanillabackfill.content.poplar.PoplarParticles.register();
        vanillabackfill.content.vegetation.TestBlocks.registerEntityTypes();
    }
}

package vanillabackfill.content;

import net.minecraft.resources.ResourceLocation;

/** Entry point for the "植被与地表" content group (1.21.5 batch). */
public final class Vegetation {
    private Vegetation() {}

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    /** Registration window for loaders that register everything at once. */
    public static void register() {
        vanillabackfill.content.vegetation.VegetationSounds.register();
        vanillabackfill.content.vegetation.VegetationParticles.register();
        vanillabackfill.content.vegetation.VegetationPredicates.register();
        registerFeatures();
        registerBlocks();
        registerItems();
        vanillabackfill.content.vegetation.VegetationEggs.register();
        vanillabackfill.content.vegetation.TestBlocks.register();
    }

    /** The worldgen FEATURE / TREE_DECORATOR_TYPE windows. */
    public static void registerFeatures() {
        vanillabackfill.content.vegetation.VegetationTreeDecorators.register();
        vanillabackfill.content.vegetation.FallenTreeFeature.register();
    }

    /** The BLOCK registry window (one event per registry on NeoForge). */
    public static void registerBlocks() {
        vanillabackfill.content.vegetation.VegetationBlocks.register();
    }

    /** The ITEM registry window: BlockItems for the landed blocks. */
    public static void registerItems() {
        vanillabackfill.content.vegetation.VegetationItems.register();
    }
}

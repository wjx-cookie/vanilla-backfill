package vanillabackfill.content;

import net.minecraft.resources.ResourceLocation;

/** Entry point for the "恶魂与坐骑" content group (1.21.6 batch). */
public final class Ghasts {
    private Ghasts() {}

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    /** Registration window for loaders that register everything at once. */
    public static void register() {
        vanillabackfill.content.ghasts.GhastsSounds.register();
        vanillabackfill.content.ghasts.GhastsEntityTypes.register();
        registerBlocks();
        registerItems();
    }

    /** The BLOCK registry window (one event per registry on NeoForge). */
    public static void registerBlocks() {
        vanillabackfill.content.ghasts.GhastsBlocks.registerBlocks();
    }

    /** The ITEM registry window: BlockItems for the landed blocks. */
    public static void registerItems() {
        vanillabackfill.content.ghasts.GhastsBlocks.registerItems();
        vanillabackfill.content.ghasts.GhastsItems.register();
    }
}

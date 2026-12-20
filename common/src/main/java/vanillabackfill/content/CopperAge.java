package vanillabackfill.content;

import net.minecraft.resources.ResourceLocation;

/** Entry point for the "铜器时代" content group (1.21.9 batch). */
public final class CopperAge {
    private CopperAge() {}

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    /** Registration window for loaders that register everything at once. */
    public static void register() {
        registerSounds();
        registerBlocks();
        registerItems();
    }

    public static void registerSounds() {
        vanillabackfill.content.copper.CopperSounds.register();
    }

    /** The BLOCK registry window. */
    public static void registerBlocks() {
        vanillabackfill.content.copper.CopperBlocks.register();
    }

    /** The ITEM registry window, including the copper armour material
     *  holder that the armour items depend on. */
    public static void registerItems() {
        vanillabackfill.content.copper.CopperBlocks.registerItems();
        vanillabackfill.content.copper.CopperItems.register();
    }
}

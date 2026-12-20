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
        registerEntityTypes();
        registerEntityTypeIds();
        registerItems();
    }

    public static void registerSounds() {
        vanillabackfill.content.copper.CopperSounds.register();
    }

    /** The BLOCK registry window. */
    public static void registerBlocks() {
        vanillabackfill.content.copper.CopperBlocks.register();
        vanillabackfill.content.copper.ShelfBlocks.register();
    }

    /** The ENTITY_TYPE window; the spawn egg needs the copper golem type. */
    public static void registerEntityTypeIds() {
        vanillabackfill.content.copper.CopperEntityTypes.register();
    }

    /** The BLOCK_ENTITY_TYPE window; needs the copper-chest blocks. */
    public static void registerEntityTypes() {
        vanillabackfill.content.copper.CopperChestBlocks.registerEntityType();
        vanillabackfill.content.copper.CopperGolemStatueBlocks.registerEntityType();
        vanillabackfill.content.copper.ShelfBlocks.registerEntityType();
    }

    /** The ITEM registry window, including the copper armour material
     *  holder that the armour items depend on. */
    public static void registerItems() {
        vanillabackfill.content.copper.CopperBlocks.registerItems();
        vanillabackfill.content.copper.ShelfBlocks.registerItems();
        vanillabackfill.content.copper.CopperItems.register();
    }
}

package vanillabackfill.content;

import net.minecraft.resources.ResourceLocation;

/** Entry point for the "收纳与基础数据" content group (1.21.2 batch). */
public final class StorageBasics {
    private StorageBasics() {}

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    /** Registration window for loaders that register everything at once. */
    public static void register() {
        registerComponents();
        registerTypes();
        registerItems();
    }

    /** The four DataComponentType entries (their own built-in registry). */
    public static void registerComponents() {
        vanillabackfill.content.storage.StorageComponents.register();
        vanillabackfill.content.storage.SalmonSize.register();
    }

    public static void registerTypes() {
        vanillabackfill.content.storage.SlotDisplayTypes.register();
    }

    /** The two banner pattern items (the ITEM registry window). */
    public static void registerItems() {
        vanillabackfill.content.storage.StorageBannerPatterns.register();
    }
}

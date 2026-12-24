package vanillabackfill.content;

import net.minecraft.resources.ResourceLocation;

/** Entry point for the 26.2 sulfur/cinnabar and 26.3 dyed stairs/slabs
 *  building sets. Registration and the exact 26.4 asset/data layer only;
 *  the separate behaviour cards (potent_sulfur, sulfur_spike, sulfur_cube)
 *  are untouched and recorded as gaps in docs/known_diffs.md. */
public final class ContentSets {
    private ContentSets() {}

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public static void register() {
        vanillabackfill.content.poplar.PoplarSounds.register();
        vanillabackfill.content.poplar.PoplarParticles.register();
        registerBlocks();
        registerItems();
    }

    public static void registerBlocks() {
        vanillabackfill.content.sets.SetsBlocks.register();
        vanillabackfill.content.poplar.PoplarBlocks.register();
        vanillabackfill.content.poplar.ShelfMushroomBlocks.register();
        vanillabackfill.content.poplar.StrawBedBlocks.register();
    }

    public static void registerItems() {
        vanillabackfill.content.sets.SetsBlocks.registerItems();
        vanillabackfill.content.poplar.PoplarBlocks.registerItems();
        vanillabackfill.content.poplar.StrawBedBlocks.registerItems();
        vanillabackfill.content.poplar.ExplorerMapItems.register();
        vanillabackfill.content.poplar.ExplorerMapListings.register();
    }
}

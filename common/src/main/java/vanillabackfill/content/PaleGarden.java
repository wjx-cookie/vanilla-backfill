package vanillabackfill.content;

import net.minecraft.resources.ResourceLocation;

/** Entry point for the pale garden content group. */
public final class PaleGarden {
    private PaleGarden() {}

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    /** Registration window for loaders that register everything at once. */
    public static void register() {
        vanillabackfill.content.palegarden.Sounds.register();
        vanillabackfill.content.palegarden.Particles.register();
        vanillabackfill.content.palegarden.PaleGardenTreeDecorators.register();
        vanillabackfill.content.palegarden.PaleGardenEntityTypes.register();
        vanillabackfill.content.palegarden.PaleGardenBlocks.register();
        vanillabackfill.content.palegarden.PaleGardenBlockEntityTypes.register();
        vanillabackfill.content.palegarden.PaleGardenItems.register();
    }
}

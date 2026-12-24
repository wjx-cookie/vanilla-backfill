package vanillabackfill.content;

import net.minecraft.resources.ResourceLocation;

/** Entry point for the 硫黄与洞穴 group's landed behaviour cards
 *  (potent_sulfur, sulfur_cube, sulfur_cube_bucket). */
public final class Sulfurs {
    private Sulfurs() {}

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public static void register() {
        vanillabackfill.content.sulfur.SulfurRegistries.registerSounds();
        vanillabackfill.content.sulfur.SulfurRegistries.registerBlocks();
        vanillabackfill.content.sulfur.SulfurRegistries.registerBlockEntityTypes();
        vanillabackfill.content.sulfur.SulfurRegistries.registerItems();
        vanillabackfill.content.sulfur.SulfurRegistries.registerEntityTypes();
    }
}

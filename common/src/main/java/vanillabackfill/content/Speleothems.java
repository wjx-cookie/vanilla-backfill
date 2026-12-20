package vanillabackfill.content;

import net.minecraft.resources.ResourceLocation;

/** Entry point for the 26.4 speleothem system: the icicle and sulfur_spike
 *  behaviour cards plus their exact 26.4 landing sounds. */
public final class Speleothems {
    private Speleothems() {}

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public static void register() {
        registerSounds();
        registerBlocks();
        registerItems();
    }

    public static void registerSounds() {
        vanillabackfill.content.speleothem.SpeleothemSounds.register();
    }

    public static void registerBlocks() {
        vanillabackfill.content.speleothem.SpeleothemBlocks.register();
    }

    public static void registerItems() {
        vanillabackfill.content.speleothem.SpeleothemBlocks.registerItems();
    }
}

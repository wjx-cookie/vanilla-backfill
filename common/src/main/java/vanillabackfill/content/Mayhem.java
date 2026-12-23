package vanillabackfill.content;

import net.minecraft.resources.ResourceLocation;

/** Entry point for the 1.21.11 content batch (spear / nautilus armour /
 *  netherite horse armour). Only the item-identity, recipe and asset layer
 *  has landed so far; the 26.4 spear component and the mount behaviours are
 *  explicit gaps recorded in docs/known_diffs.md. */
public final class Mayhem {
    private Mayhem() {}

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public static void register() {
        registerEffects();
        registerItems();
    }

    public static void registerEffects() {
        vanillabackfill.content.mayhem.MayhemEffects.register();
    }

    public static void registerItems() {
        vanillabackfill.content.mayhem.MayhemItems.register();
    }
}

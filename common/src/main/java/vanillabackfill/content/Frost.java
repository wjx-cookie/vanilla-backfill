package vanillabackfill.content;

import net.minecraft.resources.ResourceLocation;

/** Entry point for the 26.4 ice batch (brittle ice, ice crystal and the
 *  packed-ice/snow/calcite/soulshale building sets). */
public final class Frost {
    private Frost() {}

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public static void register() {
        registerSounds();
        registerEffects();
        registerParticles();
        registerEntityTypes();
        registerPotions();
        registerBlocks();
        registerItems();
    }

    public static void registerEffects() {
        vanillabackfill.content.frost.FrostEffects.register();
    }

    public static void registerParticles() {
        vanillabackfill.content.frost.FrostParticles.register();
    }

    public static void registerEntityTypes() {
        vanillabackfill.content.frost.FrostEntityTypes.register();
    }

    public static void registerPotions() {
        vanillabackfill.content.frost.FreezingPotions.register();
    }

    public static void registerSounds() {
        vanillabackfill.content.frost.FrostSounds.register();
    }

    public static void registerBlocks() {
        vanillabackfill.content.frost.FrostBlocks.register();
    }

    public static void registerItems() {
        vanillabackfill.content.frost.FrostBlocks.registerItems();
        vanillabackfill.content.frost.FrostItems.register();
    }
}

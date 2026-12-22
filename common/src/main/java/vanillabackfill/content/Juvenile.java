package vanillabackfill.content;

import net.minecraft.resources.ResourceLocation;

/** Entry point for the 幼年与音效变体 group's landed cards (golden_dandelion). */
public final class Juvenile {
    private Juvenile() {}

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public static void register() {
        registerSounds();
        registerParticles();
        registerBlocks();
        registerItems();
    }

    public static void registerSounds() {
        vanillabackfill.content.juvenile.JuvenileRegistries.registerSounds();
        vanillabackfill.content.juvenile.AnimalSoundVariantSounds.register();
        vanillabackfill.content.juvenile.TrumpetInstruments.registerSounds();
    }

    public static void registerParticles() {
        vanillabackfill.content.juvenile.JuvenileRegistries.registerParticles();
    }

    public static void registerBlocks() {
        vanillabackfill.content.juvenile.JuvenileBlocks.register();
    }

    public static void registerItems() {
        vanillabackfill.content.juvenile.JuvenileBlocks.registerItems();
    }
}

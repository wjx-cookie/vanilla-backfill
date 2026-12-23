package vanillabackfill.content;

import net.minecraft.resources.ResourceLocation;

/** Entry point for the cushion / sulfur_cube_spawn_egg identity-layer cards.
 *  Only the 26.4 item identity and exact asset/data layer has landed; the
 *  entity and component behaviours are recorded as gaps in known_diffs.md. */
public final class Extras {
    private Extras() {}

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public static void register() {
        vanillabackfill.content.extras.ExtrasItems.register();
    }
}

package vanillabackfill.content;

import net.minecraft.resources.ResourceLocation;

/** Entry point for the 长矛与亡灵坐骑 group's landed behaviour cards. */
public final class Mounts {
    private Mounts() {}

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public static void register() {
        vanillabackfill.content.mounts.MountSounds.register();
        vanillabackfill.content.mounts.MountEntityTypes.register();
        vanillabackfill.content.mounts.MountItems.register();
    }
}

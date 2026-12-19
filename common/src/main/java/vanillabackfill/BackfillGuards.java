package vanillabackfill;

import java.util.Set;

import net.minecraft.resources.ResourceLocation;

/**
 * Single place where "is this object ours?" is decided. A guard miss must
 * leave the 1.21.1 vanilla path byte-for-byte unchanged: no @Overwrite, no
 * global @Redirect, no reflection into frozen registries.
 */
public final class BackfillGuards {

    private static volatile Set<String> contentIds = Set.of();

    private BackfillGuards() {}

    /** Populated once by the registration plan; never mutates at runtime. */
    public static void installIds(Set<String> ids) {
        contentIds = Set.copyOf(ids);
    }

    public static boolean isBackfillId(ResourceLocation id) {
        return id != null && contentIds.contains(id.toString());
    }

    public static boolean isBackfillId(String id) {
        return id != null && contentIds.contains(id);
    }

    /** Master gate: every guarded injection consults this first. */
    public static boolean active() {
        return BackfillConfig.enabled() && BackfillConfig.mixinsEnabled();
    }

    /** Client-only work must additionally pass this on a dedicated server. */
    public static boolean clientVisuals() {
        return BackfillConfig.clientVisualsEnabled() && !Services.bridge().dedicatedServer();
    }
}

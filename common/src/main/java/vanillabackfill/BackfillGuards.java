package vanillabackfill;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * Single place where "is this object ours?" is decided. A guard miss must
 * leave the 1.21.1 vanilla path byte-for-byte unchanged: no @Overwrite, no
 * global @Redirect, no reflection into frozen registries.
 *
 * Ids are namespaced (minecraft:&lt;id&gt;), matching ResourceLocation.toString().
 * No path-only fallback: that would make the guard namespace-agnostic.
 */
public final class BackfillGuards {

    private static volatile Set<String> contentIds = Set.of();

    private BackfillGuards() {}

    /** Populated once by the registration plan; never mutates at runtime. */
    public static void installIds(Set<String> namespacedIds) {
        contentIds = Set.copyOf(namespacedIds);
    }

    public static boolean isBackfillId(ResourceLocation id) {
        return id != null && contentIds.contains(id.toString());
    }

    /** Accepts either a namespaced id or a bare id from the plan's unit set. */
    public static boolean isBackfillId(String id) {
        if (id == null) {
            return false;
        }
        return contentIds.contains(id) || contentIds.contains("minecraft:" + id);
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

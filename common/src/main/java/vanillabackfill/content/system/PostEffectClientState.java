package vanillabackfill.content.system;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/** Client-side mirror of the server post-effect stack, fed by the
 *  ClientPacketListener mixin and used to drive the real PostChain. */
public final class PostEffectClientState {
    private static final Set<ResourceLocation> EFFECTS = new LinkedHashSet<>();
    private PostEffectClientState() {}

    public static void apply(List<ResourceLocation> ids) {
        EFFECTS.clear();
        EFFECTS.addAll(ids);
    }

    public static Set<ResourceLocation> effects() { return EFFECTS; }
}

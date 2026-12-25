package vanillabackfill.content.system;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Card posteffect: 26.4 ServerPlayer.addPostEffect / removePostEffect /
 *  clearPostEffects semantics (boolean = whether state changed), carried by
 *  the duck instead of replacing a vanilla class. */
public final class PostEffectStack {
    private PostEffectStack() {}

    private static Set<ResourceLocation> of(ServerPlayer player) {
        return ((PostEffectDuck) player).backfill$postEffects();
    }

    public static boolean add(ServerPlayer player, ResourceLocation id) {
        return of(player).add(id);
    }

    public static boolean remove(ServerPlayer player, ResourceLocation id) {
        return of(player).remove(id);
    }

    public static boolean clear(ServerPlayer player) {
        Set<ResourceLocation> set = of(player);
        if (set.isEmpty()) return false;
        set.clear();
        return true;
    }

    public static Set<ResourceLocation> list(ServerPlayer player) {
        return of(player);
    }
}

package vanillabackfill.content.system;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/** 1.21.1 has no per-player post-effect stack; this duck (implemented by
 *  ServerPlayerPostEffectMixin) adds an additive field without replacing
 *  any vanilla class or method. */
public interface PostEffectDuck {
    Set<ResourceLocation> backfill$postEffects();
}

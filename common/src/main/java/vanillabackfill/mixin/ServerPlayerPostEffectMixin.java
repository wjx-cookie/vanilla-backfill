package vanillabackfill.mixin;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import vanillabackfill.content.system.PostEffectDuck;

/** Card posteffect: native 1.21.1 carrier for the per-player effect stack.
 *  No vanilla method is replaced, no packet is forged; the stack is
 *  server-side state queried by the /posteffect command. Client-side
 *  post-effect rendering remains an explicit documented gap. */
@Mixin(ServerPlayer.class)
public class ServerPlayerPostEffectMixin implements PostEffectDuck {
    private final Set<ResourceLocation> backfill$postEffects = new LinkedHashSet<>();

    @Override
    public Set<ResourceLocation> backfill$postEffects() {
        return this.backfill$postEffects;
    }
}

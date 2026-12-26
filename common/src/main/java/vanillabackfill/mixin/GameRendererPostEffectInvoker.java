package vanillabackfill.mixin;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Card posteffect: exposes 1.21.1's private GameRenderer.loadEffect so the
 *  client-side stack mirror can drive the real PostChain. */
@Mixin(GameRenderer.class)
public interface GameRendererPostEffectInvoker {
    @Invoker("loadEffect")
    void backfill$loadEffect(ResourceLocation id);
}

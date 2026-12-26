package vanillabackfill.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.content.system.PostEffectChainStack;

/** Card posteffect: drive the ordered 26.4 effect stack on 1.21.1's native
 *  PostChain chain, immediately BEFORE GameRenderer processes its own
 *  (top-of-stack) PostChain. No vanilla class or method is replaced. */
@Mixin(GameRenderer.class)
public class GameRendererPostEffectStackMixin {
    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V",
            at = @At(value = "INVOKE",
                     target = "Lnet/minecraft/client/renderer/PostChain;process(F)V",
                     shift = At.Shift.BEFORE),
            require = 0)
    private void backfill$processEffectStack(
            net.minecraft.client.DeltaTracker deltaTracker, boolean renderLevel,
            CallbackInfo ci) {
        PostEffectChainStack.processAll(0.0F);
    }
}

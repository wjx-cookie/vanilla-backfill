package vanillabackfill.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.content.system.PostEffectClientState;
import vanillabackfill.content.system.PostEffectSyncPayload;

/** Card posteffect: client-side reception of the native custom payload,
 *  driving 1.21.1's GameRenderer.loadEffect through the invoker. */
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerPostEffectMixin {
    @Inject(method = "handleCustomPayload", at = @At("HEAD"))
    private void backfill$receivePostEffects(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        CustomPacketPayload payload = packet.payload();
        if (!(payload instanceof PostEffectSyncPayload sync)) return;
        PostEffectClientState.apply(sync.effects());
        vanillabackfill.content.system.PostEffectChainStack.apply(sync.effects());
        if (Minecraft.getInstance().gameRenderer == null) return;
        var renderer = Minecraft.getInstance().gameRenderer;
        var effects = PostEffectClientState.effects();
        if (effects.isEmpty()) {
            // 26.4 clearPostEffects: 1.21.1's native public shutdownEffect()
            // releases the PostChain and clears postProcessorEnabled.
            renderer.shutdownEffect();
            vanillabackfill.content.system.PostEffectChainStack.close();
            return;
        }
        GameRendererPostEffectInvoker invoker = (GameRendererPostEffectInvoker) renderer;
        // 26.4 applies the stack in order; with one native PostChain the
        // top of the stack (last effect) dominates, so load that one.
        net.minecraft.resources.ResourceLocation top = null;
        for (net.minecraft.resources.ResourceLocation id : effects) top = id;
        if (top != null) invoker.backfill$loadEffect(top);
    }
}

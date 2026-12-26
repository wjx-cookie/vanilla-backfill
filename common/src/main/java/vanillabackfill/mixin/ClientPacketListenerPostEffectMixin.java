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
        if (Minecraft.getInstance().gameRenderer == null) return;
        GameRendererPostEffectInvoker invoker =
            (GameRendererPostEffectInvoker) Minecraft.getInstance().gameRenderer;
        if (!PostEffectClientState.effects().isEmpty()) {
            invoker.backfill$loadEffect(PostEffectClientState.effects().iterator().next());
        }
    }
}

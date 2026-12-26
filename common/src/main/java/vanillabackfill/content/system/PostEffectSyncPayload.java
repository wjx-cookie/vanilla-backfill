package vanillabackfill.content.system;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Card posteffect, client network synchronisation: 1.21.1's exact native
 *  custom-payload chain (CustomPacketPayload + Type + StreamCodec +
 *  ClientboundCustomPayloadPacket). The server-side effect stack is sent to
 *  the client so the real PostChain state follows /posteffect add/remove/
 *  clear, instead of the stack living only on the server. */
public record PostEffectSyncPayload(List<ResourceLocation> effects)
        implements CustomPacketPayload {
    public static final ResourceLocation ID =
        ResourceLocation.parse("backfill:post_effect_sync");

    public static final StreamCodec<RegistryFriendlyByteBuf, PostEffectSyncPayload> CODEC =
        CustomPacketPayload.codec(
            (payload, buf) -> {
                buf.writeVarInt(payload.effects().size());
                for (ResourceLocation id : payload.effects()) buf.writeResourceLocation(id);
            },
            buf -> {
                int n = buf.readVarInt();
                List<ResourceLocation> ids = new ArrayList<>(n);
                for (int i = 0; i < n; i++) ids.add(buf.readResourceLocation());
                return new PostEffectSyncPayload(ids);
            });

    public static final CustomPacketPayload.Type<PostEffectSyncPayload> TYPE =
        new CustomPacketPayload.Type<PostEffectSyncPayload>() {
            @Override public ResourceLocation id() { return ID; }
            @Override public StreamCodec<RegistryFriendlyByteBuf, PostEffectSyncPayload> codec() {
                return CODEC;
            }
        };

    @Override public CustomPacketPayload.Type<PostEffectSyncPayload> type() { return TYPE; }
}

package vanillabackfill.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import vanillabackfill.client.TrailParticleClient;
import vanillabackfill.content.palegarden.Trail;

/** NeoForge's normal client-side provider event, on the mod bus only. */
@EventBusSubscriber(modid = "backfill", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientParticleProviders {
    private ClientParticleProviders() {}

    @SubscribeEvent
    public static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
        Trail.register();
        event.registerSpriteSet(Trail.TYPE, TrailParticleClient.Provider::new);
    }
}

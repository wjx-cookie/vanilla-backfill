package vanillabackfill.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import vanillabackfill.client.FallingLeavesParticleClient;
import vanillabackfill.client.FireflyParticleClient;
import vanillabackfill.client.TrailParticleClient;
import vanillabackfill.content.palegarden.Trail;
import vanillabackfill.content.vegetation.VegetationParticles;

/** NeoForge's normal client-side provider event, on the mod bus only. */
@EventBusSubscriber(modid = "backfill", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientParticleProviders {
    private ClientParticleProviders() {}

    @SubscribeEvent
    public static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
        Trail.register();
        VegetationParticles.register();
        event.registerSpriteSet(Trail.TYPE, TrailParticleClient.Provider::new);
        event.registerSpriteSet(VegetationParticles.FIREFLY, FireflyParticleClient.Provider::new);
        event.registerSpriteSet(
                vanillabackfill.content.palegarden.Particles.get("pale_oak_leaves"),
                FallingLeavesParticleClient.Provider::new);
        for (String id : vanillabackfill.content.poplar.PoplarIds.particleIds()) {
            event.registerSpriteSet(vanillabackfill.content.poplar.PoplarParticles.get(id),
                    FallingLeavesParticleClient.Provider::new);
        }
    }
}

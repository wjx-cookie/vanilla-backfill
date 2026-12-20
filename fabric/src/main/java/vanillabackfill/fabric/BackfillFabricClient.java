package vanillabackfill.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import vanillabackfill.client.TrailParticleClient;
import vanillabackfill.content.palegarden.Trail;

/** Fabric client entrypoint: the normal place for particle providers. */
public final class BackfillFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Trail.register();
        ParticleFactoryRegistry.getInstance().register(Trail.TYPE, TrailParticleClient.Provider::new);
    }
}

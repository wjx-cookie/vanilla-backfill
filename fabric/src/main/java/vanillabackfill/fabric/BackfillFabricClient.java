package vanillabackfill.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import vanillabackfill.client.FallingLeavesParticleClient;
import vanillabackfill.client.FireflyParticleClient;
import vanillabackfill.client.TrailParticleClient;
import vanillabackfill.content.palegarden.Trail;
import vanillabackfill.content.vegetation.VegetationParticles;

/** Fabric client entrypoint: the normal place for particle providers. */
public final class BackfillFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Trail.register();
        VegetationParticles.register();
        ParticleFactoryRegistry.getInstance().register(Trail.TYPE, TrailParticleClient.Provider::new);
        ParticleFactoryRegistry.getInstance().register(VegetationParticles.FIREFLY, FireflyParticleClient.Provider::new);
        ParticleFactoryRegistry.getInstance().register(
                vanillabackfill.content.palegarden.Particles.get("pale_oak_leaves"),
                FallingLeavesParticleClient.Provider::new);
        // 26.4 FallingLeavesParticle.PoplarProvider has the same six
        // constants as PaleOakProvider, so one provider serves all three.
        for (String id : vanillabackfill.content.poplar.PoplarIds.particleIds()) {
            ParticleFactoryRegistry.getInstance().register(
                    vanillabackfill.content.poplar.PoplarParticles.get(id),
                    FallingLeavesParticleClient.Provider::new);
        }
    }
}

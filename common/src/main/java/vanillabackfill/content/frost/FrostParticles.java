package vanillabackfill.content.frost;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/** Card freezing: 26.4 ParticleTypes.FREEZING is a SimpleParticleType whose
 *  assets/minecraft/particles/freezing.json lists six freezing_0..5 sprites.
 *  1.21.1 has the same PARTICLE_TYPE registry and particle-definition shape,
 *  so this is an exact native carrier (see PoplarParticles / Juvenile). */
public final class FrostParticles {
    private static final Map<String, SimpleParticleType> REGISTERED = new LinkedHashMap<>();
    private FrostParticles() {}

    public static synchronized void register() {
        if (!REGISTERED.isEmpty()) return;
        for (String id : FrostIds.particleIds()) {
            REGISTERED.put(id, Registry.register(BuiltInRegistries.PARTICLE_TYPE,
                    vanillabackfill.content.Frost.vanilla(id),
                    new vanillabackfill.content.palegarden.Particles.Simple(false)));
        }
    }

    public static SimpleParticleType get(String id) {
        register();
        return REGISTERED.get(id);
    }
}

package vanillabackfill.content.poplar;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/** Card poplar_leaf_particles: the three 26.4-only particle types.
 *  Exact ids from 26.4 ParticleTypes.class, registered on 1.21.1's native
 *  PARTICLE_TYPE registry; sprite lists are injected verbatim from
 *  assets/minecraft/particles/<id>.json (4 sprites each). */
public final class PoplarParticles {
    private static final Map<String, SimpleParticleType> REGISTERED = new LinkedHashMap<>();
    private PoplarParticles() {}

    public static synchronized void register() {
        if (!REGISTERED.isEmpty()) return;
        for (String id : PoplarIds.particleIds()) {
            REGISTERED.put(id, Registry.register(BuiltInRegistries.PARTICLE_TYPE,
                    vanillabackfill.content.ContentSets.vanilla(id),
                    new vanillabackfill.content.palegarden.Particles.Simple(false)));
        }
    }

    public static SimpleParticleType get(String id) {
        register();
        SimpleParticleType type = REGISTERED.get(id);
        if (type == null) throw new IllegalArgumentException("unknown poplar particle: " + id);
        return type;
    }
}

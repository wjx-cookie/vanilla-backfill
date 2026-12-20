package vanillabackfill.content.palegarden;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/** Particle ids from the 26.4 snapshot that 1.21.1 lacks. */
public final class Particles {
    private static final Map<String, SimpleParticleType> REGISTERED = new LinkedHashMap<>();
    private Particles() {}

    public static void register() {
        if (!REGISTERED.isEmpty()) return;
        Trail.register();
        for (String path : PaleGardenIds.particleIds()) {
            REGISTERED.put(path, Registry.register(BuiltInRegistries.PARTICLE_TYPE,
                    vanillabackfill.content.PaleGarden.vanilla(path), new Simple(false)));
        }
    }

    public static SimpleParticleType get(String path) {
        register();
        SimpleParticleType type = REGISTERED.get(path);
        if (type == null) throw new IllegalArgumentException("unknown pale garden particle: " + path);
        return type;
    }

    /** SimpleParticleType's constructor is protected in 1.21.1. */
    public static final class Simple extends SimpleParticleType {
        public Simple(boolean overrideLimiter) { super(overrideLimiter); }
    }
}

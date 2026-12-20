package vanillabackfill.content.vegetation;

import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/** 26.4 ParticleTypes.FIREFLY = register("firefly", false); 1.21.1 lacks it.
 *  The sprite list (assets/minecraft/particles/firefly.json) and the
 *  minecraft:firefly sprite are supplied by the injected asset layer. */
public final class VegetationParticles {
    private VegetationParticles() {}
    public static SimpleParticleType FIREFLY;

    public static synchronized void register() {
        if (FIREFLY == null) {
            FIREFLY = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
                    vanillabackfill.content.Vegetation.vanilla("firefly"), new Type());
        }
    }

    /** SimpleParticleType's constructor is protected; a subclass is the
     *  normal 1.21.1 way to make one (ParticleTypes does the same). */
    private static final class Type extends SimpleParticleType {
        Type() { super(false); }
    }
}

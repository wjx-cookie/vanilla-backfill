package vanillabackfill.content;

import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/** 26.4 particle ids 1.21.1 lacks, registered the normal mod way. */
public final class BackfillParticleTypes {

    public static final SimpleParticleType FIREFLY = register("firefly", false);
    public static final SimpleParticleType COPPER_FIRE_FLAME = register("copper_fire_flame", false);

    private BackfillParticleTypes() {}

    public static void bootstrap() {}

    private static SimpleParticleType register(String path, boolean overrideLimiter) {
        ResourceLocation id = Registration.vanilla(path);
        return Registry.register(BuiltInRegistries.PARTICLE_TYPE, id, new Simple(overrideLimiter));
    }

    /** SimpleParticleType's constructor is protected in 1.21.1. */
    public static final class Simple extends SimpleParticleType {
        public Simple(boolean overrideLimiter) {
            super(overrideLimiter);
        }
    }
}

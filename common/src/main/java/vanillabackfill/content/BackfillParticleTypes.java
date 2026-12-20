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
    public static final SimpleParticleType PALE_OAK_LEAVES = register("pale_oak_leaves", false);
    public static final SimpleParticleType RED_POPLAR_LEAVES = register("red_poplar_leaves", false);
    public static final SimpleParticleType ORANGE_POPLAR_LEAVES = register("orange_poplar_leaves", false);
    public static final SimpleParticleType YELLOW_POPLAR_LEAVES = register("yellow_poplar_leaves", false);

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

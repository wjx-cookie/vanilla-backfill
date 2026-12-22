package vanillabackfill.content.juvenile;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Exact 26.4 sound events and particle types owned by golden_dandelion.
 *  Sound ids are gated on exact 26.4 audio (no lookalike substitutions).
 *  The particle sprite lists (assets/minecraft/particles/*.json) are
 *  injected verbatim; 1.21.1 reads that channel natively. */
public final class JuvenileRegistries {
    private static final Map<String, SoundEvent> SOUNDS = new LinkedHashMap<>();
    private static final Map<String, SimpleParticleType> PARTICLES = new LinkedHashMap<>();
    private static boolean soundsRegistered, particlesRegistered;
    private JuvenileRegistries() {}

    public static synchronized void registerSounds() {
        if (soundsRegistered) return;
        for (String path : JuvenileIds.soundIds()) {
            ResourceLocation id = vanillabackfill.content.Juvenile.vanilla(path);
            SOUNDS.put(path, Registry.register(BuiltInRegistries.SOUND_EVENT, id,
                    SoundEvent.createVariableRangeEvent(id)));
        }
        soundsRegistered = true;
    }

    public static synchronized void registerParticles() {
        if (particlesRegistered) return;
        for (String path : JuvenileIds.particleIds()) {
            PARTICLES.put(path, Registry.register(BuiltInRegistries.PARTICLE_TYPE,
                    vanillabackfill.content.Juvenile.vanilla(path),
                    new vanillabackfill.content.palegarden.Particles.Simple(false)));
        }
        particlesRegistered = true;
    }

    public static SoundEvent sound(String path) {
        registerSounds();
        SoundEvent e = SOUNDS.get(path);
        if (e == null) throw new IllegalArgumentException("unknown juvenile sound: " + path);
        return e;
    }

    public static SimpleParticleType particle(String path) {
        registerParticles();
        SimpleParticleType p = PARTICLES.get(path);
        if (p == null) throw new IllegalArgumentException("unknown juvenile particle: " + path);
        return p;
    }

    /** SimpleParticleType's constructor is protected in 1.21.1. */
    public static final class Simple extends SimpleParticleType {
        public Simple(boolean overrideLimiter) { super(overrideLimiter); }
    }
}

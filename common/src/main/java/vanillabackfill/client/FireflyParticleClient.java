package vanillabackfill.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * 26.4 FireflyParticle (98 lines) on the 1.21.1 client. 26.4 uses
 * SingleQuadParticle.Layer.TRANSLUCENT; 1.21.1's native counterpart is
 * PARTICLE_SHEET_TRANSLUCENT with a TextureSheetParticle (same mapping used
 * by TrailParticleClient). Lifetime 200..300, friction 0.96F, quad size
 * x0.75, alpha/light fade and the 5% drift tick are line-for-line from the
 * 26.4 source.
 *
 * The card's observable expectation is one firefly with zero velocity at the
 * given position; addParticle's velocity arguments are all 0.0, and this
 * provider's own motion is 26.4's client-side behaviour.
 *
 * All protected Particle members are touched inside the particle class
 * itself (factory), never from the provider, because 1.21.1's Particle is in
 * a different package.
 */
public final class FireflyParticleClient extends TextureSheetParticle {
    private static final float FADE_OUT_ALPHA_TIME = 0.5F;
    private static final float FADE_IN_ALPHA_TIME = 0.3F;

    private FireflyParticleClient(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
        this.speedUpWhenYMotionIsBlocked = true;
        this.friction = 0.96F;
        this.quadSize *= 0.75F;
    }

    /** 26.4 FireflyProvider.createParticle, with its own RandomSource. */
    public static FireflyParticleClient create(ClientLevel level, double x, double y, double z,
                                               double yAux, SpriteSet sprite) {
        FireflyParticleClient particle = new FireflyParticleClient(level, x, y, z);
        particle.pickSprite(sprite);
        particle.setLifetime(particle.random.nextIntBetweenInclusive(200, 300));
        particle.scale(1.5F);
        particle.setAlpha(0.0F);
        particle.setParticleSpeed(0.5 - particle.random.nextDouble(),
                particle.random.nextBoolean() ? yAux : -yAux,
                0.5 - particle.random.nextDouble());
        return particle;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /** 26.4 fades light from 0..255; 1.21.1 packed light coords cannot carry
     *  that scalar, so the firefly is full-bright (documented in known_diffs). */
    @Override
    protected int getLightColor(float partialTick) {
        return 15728880;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level.getBlockState(BlockPos.containing(this.x, this.y, this.z)).isAir()) {
            this.remove();
        } else {
            this.setAlpha(fadeAmount(lifetimeProgress(this.age), FADE_OUT_ALPHA_TIME, FADE_IN_ALPHA_TIME));
            if (this.random.nextFloat() > 0.95F || this.age == 1) {
                this.setParticleSpeed(-0.05F + 0.1F * this.random.nextFloat(),
                        -0.05F + 0.1F * this.random.nextFloat(),
                        -0.05F + 0.1F * this.random.nextFloat());
            }
        }
    }

    private float lifetimeProgress(float age) {
        return Mth.clamp(age / this.lifetime, 0.0F, 1.0F);
    }

    private static float fadeAmount(float progress, float fadeOutTime, float fadeInTime) {
        if (progress >= 1.0F - fadeInTime) {
            return (1.0F - progress) / fadeInTime;
        }
        return progress <= fadeOutTime ? progress / fadeOutTime : 1.0F;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprite;
        public Provider(SpriteSet sprite) { this.sprite = sprite; }

        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level,
                double x, double y, double z, double xAux, double yAux, double zAux) {
            return create(level, x, y, z, yAux, this.sprite);
        }
    }
}

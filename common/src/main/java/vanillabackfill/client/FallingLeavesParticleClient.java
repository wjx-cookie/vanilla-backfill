package vanillabackfill.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * 26.4 FallingParticle (108 lines) + FallingLeavesParticle.PaleOakProvider,
 * carried by 1.21.1's TextureSheetParticle. 1.21.1 natively has quadSize,
 * gravity, roll/oRoll, friction, onGround, setSize and move, so tick() is
 * line-for-line; only SingleQuadParticle.Layer.OPAQUE maps to
 * PARTICLE_SHEET_OPAQUE (same mapping as TrailParticleClient).
 *
 * PaleOakProvider's six constants: fallAcceleration 0.07F,
 * sideAcceleration 10.0F, swirl true, flowAway false, scale 2.0F,
 * startVelocity 0.021F (verified in 26.4 FallingLeavesParticle.java).
 */
public final class FallingLeavesParticleClient extends TextureSheetParticle {
    private static final float ACCELERATION_SCALE = 0.0025F;
    private static final int INITIAL_LIFETIME = 300;
    private static final int CURVE_ENDPOINT_TIME = 300;

    private float rotSpeed = (float) Math.toRadians(this.random.nextBoolean() ? -30.0 : 30.0);
    private final float spinAcceleration = (float) Math.toRadians(this.random.nextBoolean() ? -5.0 : 5.0);
    private final float windBig;
    private final boolean swirl;
    private final boolean flowAway;
    private final double xaFlowScale;
    private final double zaFlowScale;
    private final double swirlPeriod;

    private FallingLeavesParticleClient(ClientLevel level, double x, double y, double z,
            float fallAcceleration, float sideAcceleration, boolean swirl,
            boolean flowAway, float scale, float startVelocity) {
        super(level, x, y, z);
        this.windBig = sideAcceleration;
        this.swirl = swirl;
        this.flowAway = flowAway;
        this.lifetime = INITIAL_LIFETIME;
        this.gravity = fallAcceleration * 1.2F * ACCELERATION_SCALE;
        float size = scale * (this.random.nextBoolean() ? 0.05F : 0.075F);
        this.quadSize = size;
        this.setSize(size, size);
        this.friction = 1.0F;
        this.yd = -startVelocity;
        float particleRandom = this.random.nextFloat();
        this.xaFlowScale = Math.cos(Math.toRadians(particleRandom * 60.0F)) * this.windBig;
        this.zaFlowScale = Math.sin(Math.toRadians(particleRandom * 60.0F)) * this.windBig;
        this.swirlPeriod = Math.toRadians(1000.0F + particleRandom * 3000.0F);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.lifetime-- <= 0) {
            this.remove();
        }
        if (!this.removed) {
            float aliveTicks = CURVE_ENDPOINT_TIME - this.lifetime;
            float relativeAge = Math.min(aliveTicks / (float) CURVE_ENDPOINT_TIME, 1.0F);
            double xa = 0.0;
            double za = 0.0;
            if (this.flowAway) {
                xa += this.xaFlowScale * Math.pow(relativeAge, 1.25);
                za += this.zaFlowScale * Math.pow(relativeAge, 1.25);
            }
            if (this.swirl) {
                xa += relativeAge * Math.cos(relativeAge * this.swirlPeriod) * this.windBig;
                za += relativeAge * Math.sin(relativeAge * this.swirlPeriod) * this.windBig;
            }
            this.xd += xa * ACCELERATION_SCALE;
            this.zd += za * ACCELERATION_SCALE;
            this.yd = this.yd - this.gravity;
            this.rotSpeed = this.rotSpeed + this.spinAcceleration / 20.0F;
            this.oRoll = this.roll;
            this.roll = this.roll + this.rotSpeed / 20.0F;
            this.move(this.xd, this.yd, this.zd);
            if (this.onGround || this.lifetime < 299 && (this.xd == 0.0 || this.zd == 0.0)) {
                this.remove();
            }
            if (!this.removed) {
                this.xd = this.xd * this.friction;
                this.yd = this.yd * this.friction;
                this.zd = this.zd * this.friction;
                this.age++;
            }
        }
    }

    /** 26.4 FallingLeavesParticle.PaleOakProvider. */
    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        public Provider(SpriteSet sprites) { this.sprites = sprites; }

        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level,
                double x, double y, double z, double xAux, double yAux, double zAux) {
            FallingLeavesParticleClient particle = new FallingLeavesParticleClient(
                    level, x, y, z, 0.07F, 10.0F, true, false, 2.0F, 0.021F);
            particle.pickSprite(this.sprites);
            return particle;
        }
    }
}

package vanillabackfill.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import vanillabackfill.content.palegarden.Trail;

/** 26.4 TrailParticle on the 1.21.1 client. 26.4 uses
 *  SingleQuadParticle.Layer.OPAQUE (particles atlas, opaque); 1.21.1's
 *  native counterpart is PARTICLE_SHEET_OPAQUE with a TextureSheetParticle.
 *  Colour scaling, quad size, lerp-to-target tick and full-bright light are
 *  line-for-line from TrailParticle.java. */
public final class TrailParticleClient extends TextureSheetParticle {
    private final Vec3 target;

    private TrailParticleClient(ClientLevel level, double x, double y, double z,
            double xAux, double yAux, double zAux, Vec3 target, int color) {
        super(level, x, y, z, xAux, yAux, zAux);
        int scaled = FastColor.ARGB32.color(
                FastColor.ARGB32.alpha(color),
                clamp((int) (FastColor.ARGB32.red(color) * (0.875F + this.random.nextFloat() * 0.25F))),
                clamp((int) (FastColor.ARGB32.green(color) * (0.875F + this.random.nextFloat() * 0.25F))),
                clamp((int) (FastColor.ARGB32.blue(color) * (0.875F + this.random.nextFloat() * 0.25F))));
        this.rCol = FastColor.ARGB32.red(scaled) / 255.0F;
        this.gCol = FastColor.ARGB32.green(scaled) / 255.0F;
        this.bCol = FastColor.ARGB32.blue(scaled) / 255.0F;
        this.quadSize = 0.26F;
        this.target = target;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            int ticksRemaining = this.lifetime - this.age;
            double alpha = 1.0 / ticksRemaining;
            this.x = Mth.lerp(alpha, this.x, this.target.x());
            this.y = Mth.lerp(alpha, this.y, this.target.y());
            this.z = Mth.lerp(alpha, this.z, this.target.z());
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 15728880;
    }

    /** Fabric SpriteAwareFactory / NeoForge registerSpriteSet both supply a
     *  SpriteSet; the 1.21.1 description file supplies minecraft:generic_0. */
    public static final class Provider implements ParticleProvider<Trail.Options> {
        private final SpriteSet sprite;
        public Provider(SpriteSet sprite) { this.sprite = sprite; }

        @Override
        public Particle createParticle(Trail.Options options, ClientLevel level,
                double x, double y, double z, double xAux, double yAux, double zAux) {
            TrailParticleClient particle = new TrailParticleClient(
                    level, x, y, z, xAux, yAux, zAux, options.target(), options.color());
            particle.pickSprite(this.sprite);
            particle.setLifetime(options.duration());
            return particle;
        }
    }
}

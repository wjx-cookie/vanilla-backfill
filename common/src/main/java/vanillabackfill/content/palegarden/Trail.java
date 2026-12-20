package vanillabackfill.content.palegarden;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * 26.4 TrailParticleOption(target, color, duration), registered under the
 * vanilla id "minecraft:trail". 1.21.1 has no Vec3.STREAM_CODEC / no
 * RGB_COLOR_CODEC, so the payload is carried by the native ParticleType
 * contract with the SAME wire shape: three doubles (target), one INT (color),
 * one VAR_INT (duration). The codec keeps 26.4's field names ("target",
 * "color", "duration") with the 1.21.1 ARGB_COLOR_CODEC / POSITIVE_INT.
 * The client-side ParticleProvider is registered by the loaders.
 */
public final class Trail {
    public static ParticleType<Options> TYPE;
    private Trail() {}

    public static void register() {
        if (TYPE == null) {
            TYPE = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
                    vanillabackfill.content.PaleGarden.vanilla("trail"), new Type());
        }
    }

    public record Options(Vec3 target, int color, int duration) implements ParticleOptions {
        @Override public ParticleType<?> getType() { return TYPE; }
    }

    public static final class Type extends ParticleType<Options> {
        Type() { super(false); }

        @Override
        public MapCodec<Options> codec() {
            return RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Vec3.CODEC.fieldOf("target").forGetter(Options::target),
                    ExtraCodecs.ARGB_COLOR_CODEC.fieldOf("color").forGetter(Options::color),
                    ExtraCodecs.POSITIVE_INT.fieldOf("duration").forGetter(Options::duration)
            ).apply(instance, Options::new));
        }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, Options> streamCodec() {
            return StreamCodec.of(
                    (buf, o) -> {
                        buf.writeDouble(o.target.x);
                        buf.writeDouble(o.target.y);
                        buf.writeDouble(o.target.z);
                        buf.writeInt(o.color);
                        buf.writeVarInt(o.duration);
                    },
                    buf -> new Options(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                            buf.readInt(), buf.readVarInt()));
        }
    }
}

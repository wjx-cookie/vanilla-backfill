package vanillabackfill.content.palegarden;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

/**
 * 26.4 TrailParticleOption(target, color, duration), registered under the
 * vanilla id "minecraft:trail". 1.21.1 has no such particle type, so the
 * payload shape is reproduced with the native ParticleType/ParticleOptions
 * contract; the client-side ParticleProvider is recorded as an asset gap in
 * docs/known_diffs.md instead of being silently replaced by dust particles.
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
                    Codec.DOUBLE.fieldOf("x").forGetter(o -> o.target.x),
                    Codec.DOUBLE.fieldOf("y").forGetter(o -> o.target.y),
                    Codec.DOUBLE.fieldOf("z").forGetter(o -> o.target.z),
                    Codec.INT.fieldOf("color").forGetter(Options::color),
                    Codec.INT.fieldOf("duration").forGetter(Options::duration)
            ).apply(instance, (x, y, z, color, duration) ->
                    new Options(new Vec3(x, y, z), color, duration)));
        }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, Options> streamCodec() {
            return StreamCodec.of(
                    (buf, o) -> {
                        buf.writeDouble(o.target.x);
                        buf.writeDouble(o.target.y);
                        buf.writeDouble(o.target.z);
                        buf.writeVarInt(o.color);
                        buf.writeVarInt(o.duration);
                    },
                    buf -> new Options(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                            buf.readVarInt(), buf.readVarInt()));
        }
    }
}

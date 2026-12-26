package vanillabackfill.content.system;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;

/** Card environment_attributes: 26.4 GaussianSampler +
 *  SpatialAttributeInterpolator + AttributeTrackSampler(Timeline), lowered
 *  onto 1.21.1's exact native carriers (Mth.lerp/floor, QuartPos,
 *  Holder<Biome>, BiomeSpecialEffects, Level.getGameTime).
 *
 *  26.4 GaussianSampler: GAUSSIAN_SAMPLE_RADIUS=2, BREADTH=6,
 *  kernel {0,1,4,6,4,1,0}, position.subtract(0.5), 6^3 loop with
 *  Mth.lerp(relative, kernel[i+1], kernel[i]), sampleIndex = integral-2+i.
 *  26.4 SpatialAttributeInterpolator: weightsBySource (Reference2Double),
 *  sampleBiomes(position.scale(0.25)) -> QuartPos.toBlock(q)+2,
 *  accumulate(weight, attributes), applyAttributeLayer with relative
 *  fraction lerp and the single-source fast path.
 *  26.4 AttributeTrackSampler: TimeBased layer caching by cacheTickId,
 *  sampling KeyframeTrackSampler at clock totalTicks, then modifier.apply.
 *
 *  Explicit reductions: 1.21.1 has no WorldClock/ClockManager/
 *  KeyframeTrack/EnvironmentAttributeMap, so the "attributes" sources are
 *  the native BiomeSpecialEffects at sampled positions, the clock is
 *  Level.getGameTime(), and KeyframeTrack is carried by the self-owned
 *  BackfillKeyframeTrack below. Every 26.4 constant above is exact. */
public final class EnvironmentAttributeInterpolation {
    public static final int GAUSSIAN_SAMPLE_RADIUS = 2;
    public static final int GAUSSIAN_SAMPLE_BREADTH = 6;
    public static final double[] GAUSSIAN_SAMPLE_KERNEL =
        {0.0, 1.0, 4.0, 6.0, 4.0, 1.0, 0.0};
    private EnvironmentAttributeInterpolation() {}

    public interface Accumulator {
        void accumulate(int sampleX, int sampleY, int sampleZ, double weight);
    }

    /** 26.4 GaussianSampler.sample, verbatim on 1.21.1 Mth. */
    public static void gaussianSample(Vec3 position, Accumulator accumulator) {
        Vec3 p = position.subtract(0.5, 0.5, 0.5);
        int ix = Mth.floor(p.x()), iy = Mth.floor(p.y()), iz = Mth.floor(p.z());
        double rx = p.x() - ix, ry = p.y() - iy, rz = p.z() - iz;
        for (int z = 0; z < GAUSSIAN_SAMPLE_BREADTH; z++) {
            double wz = Mth.lerp(rz, GAUSSIAN_SAMPLE_KERNEL[z + 1], GAUSSIAN_SAMPLE_KERNEL[z]);
            int sz = iz - GAUSSIAN_SAMPLE_RADIUS + z;
            for (int x = 0; x < GAUSSIAN_SAMPLE_BREADTH; x++) {
                double wx = Mth.lerp(rx, GAUSSIAN_SAMPLE_KERNEL[x + 1], GAUSSIAN_SAMPLE_KERNEL[x]);
                int sx = ix - GAUSSIAN_SAMPLE_RADIUS + x;
                for (int y = 0; y < GAUSSIAN_SAMPLE_BREADTH; y++) {
                    double wy = Mth.lerp(ry, GAUSSIAN_SAMPLE_KERNEL[y + 1], GAUSSIAN_SAMPLE_KERNEL[y]);
                    int sy = iy - GAUSSIAN_SAMPLE_RADIUS + y;
                    accumulator.accumulate(sx, sy, sz, wx * wy * wz);
                }
            }
        }
    }

    /** 26.4 SpatialAttributeInterpolator on native BiomeSpecialEffects. */
    public static final class SpatialInterpolator {
        private final Map<String, Double> weightsBySource = new LinkedHashMap<>();
        private final ServerLevel level;

        public SpatialInterpolator(ServerLevel level) { this.level = level; }

        public void clear() { weightsBySource.clear(); }

        /** 26.4 sampleBiomes(position.scale(0.25)) with QuartPos.toBlock+2. */
        public SpatialInterpolator sampleBiomes(Vec3 pos) {
            clear();
            gaussianSample(pos.scale(0.25), (qx, qy, qz, weight) -> {
                int bx = QuartPos.toBlock(qx) + 2;
                int by = QuartPos.toBlock(qy) + 2;
                int bz = QuartPos.toBlock(qz) + 2;
                Biome b = level.getBiome(new net.minecraft.core.BlockPos(bx, by, bz)).value();
                accumulate(weight, String.valueOf(
                    b.getSpecialEffects().getFogColor()));
            });
            return this;
        }

        public SpatialInterpolator accumulate(double weight, String source) {
            weightsBySource.merge(source, weight, Double::sum);
            return this;
        }

        /** 26.4 applyAttributeLayer: relativeFraction lerp with the
         *  single-source fast path and an accumulated weight. */
        public double applyAttributeLayer(double baseValue) {
            if (weightsBySource.isEmpty()) return baseValue;
            if (weightsBySource.size() == 1) {
                return Double.parseDouble(weightsBySource.keySet().iterator().next());
            }
            double result = 0.0, accumulated = 0.0;
            boolean first = true;
            for (Map.Entry<String, Double> e : weightsBySource.entrySet()) {
                double w = e.getValue();
                double sourceValue = Double.parseDouble(e.getKey());
                accumulated += w;
                if (first) { result = sourceValue; first = false; }
                else {
                    float fraction = (float) (w / accumulated);
                    result = Mth.lerp(fraction, (float) result, (float) sourceValue);
                }
            }
            return result;
        }
    }

    /** 1.21.1 carrier of 26.4 KeyframeTrack/KeyframeTrackSampler: linear
     *  keyframes with a period, sampled at Level.getGameTime(). */
    public static final class BackfillKeyframeTrack {
        private final float[] times;
        private final float[] values;
        private final int periodTicks;

        public BackfillKeyframeTrack(float[] times, float[] values, int periodTicks) {
            if (times.length != values.length || times.length == 0) {
                throw new IllegalArgumentException("keyframe track needs equal non-empty arrays");
            }
            this.times = times; this.values = values; this.periodTicks = periodTicks;
        }

        /** 26.4 KeyframeTrackSampler.sample(totalTicks) shape. */
        public float sample(long totalTicks) {
            long t = periodTicks > 0 ? totalTicks % periodTicks : totalTicks;
            int i = 0;
            while (i < times.length - 1 && t > times[i + 1]) i++;
            if (i >= times.length - 1) return values[values.length - 1];
            float alpha = (t - times[i]) / (times[i + 1] - times[i]);
            return Mth.lerp(Mth.clamp(alpha, 0.0F, 1.0F), values[i], values[i + 1]);
        }
    }

    /** 26.4 AttributeTrackSampler.applyTimeBased: cache by cacheTickId. */
    public static final class TimeBasedSampler {
        private final BackfillKeyframeTrack track;
        private final ServerLevel level;
        private int cachedTickId = -1;
        private float cachedArgument;

        public TimeBasedSampler(BackfillKeyframeTrack track, ServerLevel level) {
            this.track = track; this.level = level;
        }

        public float argument(int cacheTickId) {
            if (cacheTickId != this.cachedTickId) {
                this.cachedTickId = cacheTickId;
                this.cachedArgument = track.sample(level.getGameTime());
            }
            return this.cachedArgument;
        }

        /** 26.4 modifier.apply(baseValue, argument) with the ADD modifier. */
        public float applyTimeBased(float baseValue, int cacheTickId) {
            return baseValue + argument(cacheTickId);
        }
    }
}

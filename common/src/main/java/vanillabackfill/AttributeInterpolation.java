package vanillabackfill;

/**
 * Reusable interpolation kernels from the 26.4 attribute layer, written
 * against plain Java so they can be consumed by the 1.21.1 existing layers.
 * Kernel values and loop bounds are not approximations.
 */
public final class AttributeInterpolation {

    /** GaussianSampler: radius 2, span 6, seven-tap kernel. */
    public static final int SAMPLE_RADIUS = 2;
    public static final int SAMPLE_SPAN = 6;
    public static final float[] KERNEL = {0.0F, 1.0F, 4.0F, 6.0F, 4.0F, 1.0F, 0.0F};

    private AttributeInterpolation() {}

    public interface Accumulator {
        void accept(int x, int y, int z, float weight);
    }

    /** Three nested axes, 6 * 6 * 6 = 216 accumulations, in x/y/z order. */
    public static void sample(double x, double y, double z, Accumulator out) {
        double cx = x - 0.5D, cy = y - 0.5D, cz = z - 0.5D;
        int ix = floor(cx), iy = floor(cy), iz = floor(cz);
        float fx = (float) (cx - ix), fy = (float) (cy - iy), fz = (float) (cz - iz);
        for (int zi = 0; zi < SAMPLE_SPAN; zi++) {
            float wz = lerp(fz, KERNEL[zi + 1], KERNEL[zi]);
            int sz = iz - SAMPLE_RADIUS + zi;
            for (int xi = 0; xi < SAMPLE_SPAN; xi++) {
                float wx = lerp(fx, KERNEL[xi + 1], KERNEL[xi]);
                int sx = ix - SAMPLE_RADIUS + xi;
                for (int yi = 0; yi < SAMPLE_SPAN; yi++) {
                    float wy = lerp(fy, KERNEL[yi + 1], KERNEL[yi]);
                    int sy = iy - SAMPLE_RADIUS + yi;
                    out.accept(sx, sy, sz, wx * wy * wz);
                }
            }
        }
    }

    public static int accumulatedSamples() {
        return SAMPLE_SPAN * SAMPLE_SPAN * SAMPLE_SPAN;
    }

    public static float lerp(float ratio, float a, float b) {
        return a + ratio * (b - a);
    }

    /** ofDegrees: normalise the wrap, then clamp the step to maxDelta. */
    public static float ofDegrees(float start, float target, float ratio, float maxDelta) {
        float delta = wrapDegrees(target - start);
        if (Math.abs(delta) >= maxDelta) {
            return target;
        }
        return start + ratio * delta;
    }

    /** ofStep: no intermediate value. */
    public static float ofStep(float start, float target, float ratio, float threshold) {
        return ratio >= threshold ? target : start;
    }

    public static float wrapDegrees(float degrees) {
        float d = degrees % 360.0F;
        if (d >= 180.0F) d -= 360.0F;
        if (d < -180.0F) d += 360.0F;
        return d;
    }

    private static int floor(double v) {
        int i = (int) v;
        return v < i ? i - 1 : i;
    }
}

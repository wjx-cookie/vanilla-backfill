package vanillabackfill.content.system;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.phys.Vec3;

/** Card environment_attributes, 26.4's layered attribute system on 1.21.1's
 *  native carriers.
 *
 *  Source: 26.4 EnvironmentAttributeSystem.ValueSampler /
 *  EnvironmentAttributeLayer / EnvironmentAttributeMap /
 *  LerpFunction / FloatModifier (decompiled, _audit/java).
 *  Faithful pieces:
 *   - layers are Constant / Time-based / Positional (EnvironmentAttributeLayer);
 *   - computeValuePositional / computeValueNotPositional fold the layers in
 *     order from baseValue, skipping Positional for dimension values;
 *   - getValuePerLayer reports "Base value" (-1) then the layer values with
 *     kindName "Constant"/"Time-based"/"Positional"/"Biome", and a disabled
 *     flag (ValueSampler.setLayerDisabled rebuilds `layers` and invalidates
 *     the tick cache via cacheTickId++);
 *   - LerpFunction.ofFloat() = Mth::lerp, ofInteger() = Mth::lerpInt,
 *     ofStep(1.0F) = CONSTANT, ofDegrees(maxDelta) wraps degrees,
 *     ofColor() = srgb lerp; FloatModifier ALPHA_BLEND = lerp(subject,
 *     value, alpha), ADD/SUBTRACT/MULTIPLY/MINIMUM/MAXIMUM;
 *   - BiomeLayer is a Positional layer reading the biome's attributes map
 *     (here: 1.21.1's native BiomeSpecialEffects).
 *
 *  Explicit reduction: 1.21.1 has no EnvironmentAttributeMap codec, no
 *  SpatialAttributeInterpolator GaussianSampler, no Timeline/ClockManager
 *  and no AttributeTrackSampler; those layers are not synthesised. The
 *  pinned 52-id registry and biome effects remain the real value source. */
public final class EnvironmentAttributeLayers {
    private EnvironmentAttributeLayers() {}

    public enum Kind { CONSTANT, TIME_BASED, POSITIONAL, BIOME }

    /** 26.4 EnvironmentAttributeLayerValues.LayerValue. */
    public static final class LayerValue {
        private final int index;
        private final String kind, modifier;
        private final Object value;
        private final boolean disabled;
        LayerValue(int index, String kind, String modifier, Object value, boolean disabled) {
            this.index = index; this.kind = kind; this.modifier = modifier;
            this.value = value; this.disabled = disabled;
        }
        public int index() { return index; }
        public String kind() { return kind; }
        public String modifier() { return modifier; }
        public Object value() { return value; }
        public boolean disabled() { return disabled; }
        public String describe() {
            return index + " " + kind + (modifier == null ? "" : " " + modifier)
                    + " -> " + value + (disabled ? " (disabled)" : "");
        }
    }

    /** 26.4 LerpFunction, on 1.21.1's native Mth. */
    public interface Lerp {
        Object apply(float alpha, Object from, Object to);

        static float ofFloat(float alpha, float from, float to) { return Mth.lerp(alpha, from, to); }
        static int ofInteger(float alpha, int from, int to) { return Mth.lerpInt(alpha, from, to); }
        /** LerpFunction.CONSTANT = ofStep(1.0F). */
        static Object ofStep(float threshold, float alpha, Object from, Object to) {
            return alpha >= threshold ? to : from;
        }
        static float ofDegrees(float maxDelta, float alpha, float from, float to) {
            float delta = Mth.wrapDegrees(to - from);
            return Math.abs(delta) >= maxDelta ? to : from + alpha * delta;
        }
        /** FloatModifier.ALPHA_BLEND: lerp(argument.alpha(), subject, value()). */
        static float alphaBlend(float alpha, float subject, float value) {
            return Mth.lerp(alpha, subject, value);
        }
        static float add(float a, float b) { return a + b; }
        static float subtract(float a, float b) { return a - b; }
        static float multiply(float a, float b) { return a * b; }
        static float minimum(float a, float b) { return Math.min(a, b); }
        static float maximum(float a, float b) { return Math.max(a, b); }
        /** LerpFunction.ofListCrossFade: alpha 0 -> from, 1 -> to, else both. */
        static <T> List<T> ofListCrossFade(float alpha, List<T> from, List<T> to) {
            if (alpha == 0.0F) return from;
            if (alpha == 1.0F) return to;
            List<T> out = new ArrayList<>(from.size() + to.size());
            out.addAll(from);
            out.addAll(to);
            return out;
        }
    }

    /** A fold step: 26.4 applyConstant / applyTimeBased / applyPositional. */
    public interface Step {
        Object apply(Kind kind, Object base, Vec3 pos, int cacheTickId,
                     ServerLevel level, BlockPos blockPos);
    }

    /** The layer list for one attribute. */
    public static final class Sampler {
        private final String id;
        private final Object baseValue;
        private final List<Step> allLayers = new ArrayList<>();
        private final List<Kind> kinds = new ArrayList<>();
        private final Map<Integer, Boolean> disabled = new LinkedHashMap<>();
        private int cacheTickId;
        private Object cachedDimensionValue;

        Sampler(String id, Object baseValue) { this.id = id; this.baseValue = baseValue; }

        public Sampler add(Kind kind, Step step) {
            kinds.add(kind); allLayers.add(step); return this;
        }

        public void setLayerDisabled(int index, boolean value) {
            disabled.put(index, value);
            invalidateTickCache(); // 26.4 setLayerDisabled does exactly this
        }

        public void invalidateTickCache() {
            cachedDimensionValue = null;
            cacheTickId++;
        }

        private boolean isDisabled(int i) { return Boolean.TRUE.equals(disabled.get(i)); }

        /** 26.4 computeValuePositional. */
        public Object computeValuePositional(ServerLevel level, BlockPos pos) {
            Object result = baseValue;
            Vec3 v = Vec3.atCenterOf(pos);
            for (int i = 0; i < allLayers.size(); i++) {
                if (isDisabled(i)) continue;
                result = allLayers.get(i).apply(kinds.get(i), result, v, cacheTickId, level, pos);
            }
            return sanitize(result);
        }

        /** 26.4 computeValueNotPositional: Positional layers are skipped. */
        public Object computeValueNotPositional(ServerLevel level, BlockPos pos) {
            if (cachedDimensionValue != null) return cachedDimensionValue;
            Object result = baseValue;
            for (int i = 0; i < allLayers.size(); i++) {
                if (isDisabled(i) || kinds.get(i) == Kind.POSITIONAL
                        || kinds.get(i) == Kind.BIOME) continue;
                result = allLayers.get(i).apply(kinds.get(i), result, null,
                        cacheTickId, level, pos);
            }
            cachedDimensionValue = sanitize(result);
            return cachedDimensionValue;
        }

        /** Attach the 26.4 Gaussian spatial interpolation as a Positional
         *  layer on the native BiomeSpecialEffects chain. */
        public Sampler addSpatialInterpolation(ServerLevel level) {
            return add(Kind.POSITIONAL, (kind, base, v, tick, lvl, bp) -> {
                EnvironmentAttributeInterpolation.SpatialInterpolator interp =
                    new EnvironmentAttributeInterpolation.SpatialInterpolator(lvl);
                interp.sampleBiomes(v);
                return interp.applyAttributeLayer(
                    base instanceof Number n ? n.doubleValue() : 0.0);
            });
        }

        /** Attach the 26.4 Timeline (AttributeTrackSampler) TimeBased layer. */
        public Sampler addTimeline(ServerLevel level,
                EnvironmentAttributeInterpolation.BackfillKeyframeTrack track) {
            EnvironmentAttributeInterpolation.TimeBasedSampler ts =
                new EnvironmentAttributeInterpolation.TimeBasedSampler(track, level);
            return add(Kind.TIME_BASED, (kind, base, v, tick, lvl, bp) ->
                ts.applyTimeBased(base instanceof Number n ? n.floatValue() : 0.0F, tick));
        }

        /** 26.4 getValuePerLayer: "Base value" at -1, then each layer. */
        public List<LayerValue> getValuePerLayer(ServerLevel level, BlockPos pos) {
            List<LayerValue> out = new ArrayList<>();
            Object result = baseValue;
            out.add(new LayerValue(-1, "Base value", null, result, false));
            Vec3 v = Vec3.atCenterOf(pos);
            for (int i = 0; i < allLayers.size(); i++) {
                boolean off = isDisabled(i);
                if (!off) {
                    result = allLayers.get(i).apply(kinds.get(i), result, v,
                            cacheTickId, level, pos);
                }
                out.add(new LayerValue(i, kindName(kinds.get(i)), null, result, off));
            }
            return out;
        }

        public Object baseValue() { return baseValue; }
        public String id() { return id; }
    }

    private static String kindName(Kind k) {
        return switch (k) {
            case CONSTANT -> "Constant";
            case TIME_BASED -> "Time-based";
            case POSITIONAL -> "Positional";
            case BIOME -> "Biome";
        };
    }

    private static Object sanitize(Object value) {
        if (value instanceof Float f && Float.isNaN(f)) return 0.0F;
        return value;
    }

    /** Build the layer list for an attribute from the pinned 26.4 default
     *  and 1.21.1's native BiomeSpecialEffects (26.4 BiomeLayer is a
     *  Positional layer). */
    public static Sampler sampler(String id, ServerLevel level, BlockPos pos) {
        EnvironmentAttributeSystem.registerAttributes();
        EnvironmentAttributeSystem.Attribute attr =
            EnvironmentAttributeSystem.REGISTRY.get(net.minecraft.resources.ResourceLocation.parse(id));
        if (attr == null) return null;
        Sampler s = new Sampler(id, attr.defaultValue());
        // BiomeLayer: exact 26.4 Positional layer shape, native read here.
        s.add(Kind.BIOME, (kind, base, v, tick, lvl, bp) -> {
            BiomeSpecialEffects fx = lvl.getBiome(bp).value().getSpecialEffects();
            switch (id) {
                case "visual/fog_color": return Integer.toHexString(fx.getFogColor());
                case "visual/water_fog_color": return Integer.toHexString(fx.getWaterFogColor());
                case "visual/sky_color": return Integer.toHexString(fx.getSkyColor());
                case "audio/background_music":
                    return fx.getBackgroundMusic()
                        .map(m -> m.getEvent().value().getLocation().toString()).orElse("none");
                case "audio/ambient_sounds":
                    return fx.getAmbientLoopSoundEvent()
                        .map(h -> h.value().getLocation().toString()).orElse("none");
                case "visual/ambient_particles":
                    return fx.getAmbientParticleSettings().map(Object::toString).orElse("[]");
                default: return base;
            }
        });
        return s;
    }
}

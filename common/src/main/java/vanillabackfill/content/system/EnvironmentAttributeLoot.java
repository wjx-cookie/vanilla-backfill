package vanillabackfill.content.system;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.level.storage.loot.providers.number.LootNumberProviderType;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.phys.Vec3;

/** Card environment_attributes, loot wiring: 26.4's environment-attribute
 *  loot condition and numeric provider are landed on 1.21.1's exact native
 *  registries (BuiltInRegistries.LOOT_CONDITION_TYPE /
 *  LOOT_NUMBER_PROVIDER_TYPE) and interfaces (LootItemCondition /
 *  NumberProvider / MapCodec). Values come from the same
 *  EnvironmentAttributeSystem 52-entry registry + native biome effects
 *  layer used by /environmentattribute, so a loot table can now really
 *  consult an environment attribute instead of only listing it. */
public final class EnvironmentAttributeLoot {
    public static LootItemConditionType CONDITION;
    public static LootNumberProviderType PROVIDER;
    private static boolean registered;
    private EnvironmentAttributeLoot() {}

    public static synchronized void register() {
        if (registered) return;
        CONDITION = Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE,
                ResourceLocation.parse("backfill:environment_attribute"),
                new LootItemConditionType(Condition.CODEC));
        PROVIDER = Registry.register(BuiltInRegistries.LOOT_NUMBER_PROVIDER_TYPE,
                ResourceLocation.parse("backfill:environment_attribute"),
                new LootNumberProviderType(Provider.CODEC));
        registered = true;
    }

    private static Object value(LootContext ctx, String id) {
        ServerLevel level = ctx.getLevel();
        Vec3 origin = ctx.getParamOrNull(LootContextParams.ORIGIN);
        BlockPos pos = origin == null
                ? BlockPos.ZERO : BlockPos.containing(origin);
        return EnvironmentAttributeSystem.value(id, level, pos);
    }

    private static float asFloat(Object v) {
        if (v instanceof Number n) return n.floatValue();
        try { return Float.parseFloat(String.valueOf(v)); }
        catch (RuntimeException e) { return 0.0F; }
    }

    public static final class Condition implements LootItemCondition {
        public static final MapCodec<Condition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                net.minecraft.resources.ResourceLocation.CODEC.fieldOf("attribute")
                        .forGetter(c -> c.attribute),
                com.mojang.serialization.Codec.FLOAT.optionalFieldOf("min", Float.NEGATIVE_INFINITY)
                        .forGetter(c -> c.min),
                com.mojang.serialization.Codec.FLOAT.optionalFieldOf("max", Float.POSITIVE_INFINITY)
                        .forGetter(c -> c.max)
        ).apply(i, Condition::new));

        private final ResourceLocation attribute;
        private final float min, max;

        public Condition(ResourceLocation attribute, float min, float max) {
            this.attribute = attribute;
            this.min = min;
            this.max = max;
        }

        @Override public boolean test(LootContext ctx) {
            register();
            Object v = value(ctx, attribute.toString());
            if (v == null) return false;
            float f = asFloat(v);
            return f >= this.min && f <= this.max;
        }

        @Override public LootItemConditionType getType() { register(); return CONDITION; }
    }

    public static final class Provider implements NumberProvider {
        public static final MapCodec<Provider> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                net.minecraft.resources.ResourceLocation.CODEC.fieldOf("attribute")
                        .forGetter(p -> p.attribute)
        ).apply(i, Provider::new));

        private final ResourceLocation attribute;
        public Provider(ResourceLocation attribute) { this.attribute = attribute; }

        @Override public float getFloat(LootContext ctx) {
            register();
            Object v = value(ctx, attribute.toString());
            return v == null ? 0.0F : asFloat(v);
        }

        @Override public LootNumberProviderType getType() { register(); return PROVIDER; }
    }
}

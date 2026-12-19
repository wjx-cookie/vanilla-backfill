package vanillabackfill;

import java.util.Set;

/**
 * 26.4 split loot number providers into integer and float packages. 1.21.1
 * already has a single NumberProvider dispatch, so the split is folded back
 * into one name space: the type name plus the precision it was split by.
 *
 * Integer side keeps exact arithmetic and swallows overflow to 0; float side
 * maps NaN to 0.0. These are the observable fallbacks, not a rewrite of the
 * provider logic, which is implemented per unit when it lands.
 */
public final class LootNumberProviderKinds {

    public enum Precision { INT, FLOAT }

    private LootNumberProviderKinds() {}

    public static final Set<String> INT_KINDS = Set.of(
            "Absolute",
            "Average",
            "BinomialDistributionGenerator",
            "ConditionalValue",
            "ConstantValue",
            "ContextIntProvider",
            "ContextIntProviderTypes",
            "ContextIntProviders",
            "Difference",
            "EnvironmentAttributeValue",
            "FloorModulus",
            "FloorQuotient",
            "FromFloat",
            "Maximum",
            "Minimum",
            "Modulus",
            "Negate",
            "NumberDispatcher",
            "Power",
            "Product",
            "Quotient",
            "ScoreboardValue",
            "StorageValue",
            "Sum",
            "UniformGenerator",
            "WeightedListValue"
    );

    public static final Set<String> FLOAT_KINDS = Set.of(
            "Absolute",
            "Average",
            "Ceiling",
            "ConditionalValue",
            "ConstantValue",
            "ContextFloatProvider",
            "ContextFloatProviderTypes",
            "ContextFloatProviders",
            "Cosine",
            "Difference",
            "EnchantmentLevelProvider",
            "EnvironmentAttributeValue",
            "Floor",
            "FromInt",
            "Length",
            "Maximum",
            "Minimum",
            "Modulus",
            "Negate",
            "NumberDispatcher",
            "Power",
            "Product",
            "Quotient",
            "Round",
            "Sine",
            "SquareRoot",
            "StorageValue",
            "Sum",
            "Truncate",
            "UniformGenerator",
            "WeightedListValue"
    );

    public static Precision precision(String name) {
        if (INT_KINDS.contains(name)) return Precision.INT;
        if (FLOAT_KINDS.contains(name)) return Precision.FLOAT;
        return null;
    }

    /** Overflow / NaN fallback transcribed from the extracted logic. */
    public static Number fallback(Precision p) {
        return p == Precision.INT ? Integer.valueOf(0) : Float.valueOf(0.0F);
    }

    public static int count() {
        return INT_KINDS.size() + FLOAT_KINDS.size();
    }
}

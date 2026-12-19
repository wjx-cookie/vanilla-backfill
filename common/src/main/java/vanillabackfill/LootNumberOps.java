package vanillabackfill;

import java.util.List;
import java.util.function.IntBinaryOperator;

/**
 * The 26.4 int/float loot provider split folded back onto the single 1.21.1
 * NumberProvider layer (see LootNumberProviderKinds).
 *
 * Integer side: exact arithmetic accumulated in a long, then checked;
 * overflow is swallowed to 0 by the caller. Float side: NaN becomes 0.0.
 * The rules below are transcribed from providers/number/{ints,floats}/*.txt.
 */
public final class LootNumberOps {

    private LootNumberOps() {}

    /** ints/Sum: empty input set yields 0; long accumulation checked once. */
    public static int intSum(List<Integer> inputs) {
        long total = 0L;
        for (int v : inputs) {
            total += v;
        }
        return checkedInt(total);
    }

    /** ints/Product, Difference, Quotient, Modulus, FloorQuotient, FloorModulus. */
    public static int intBinary(int left, int right, IntBinaryOperator op) {
        return checkedInt((long) op.applyAsInt(left, right));
    }

    public static int intDifference(int left, int right) {
        return checkedInt((long) left - right);
    }

    /** ints/Quotient: truncate toward zero; MIN_VALUE / -1 throws. */
    public static int intQuotient(int left, int right) {
        if (right == 0) {
            throw new ArithmeticException("division by zero");
        }
        if (left == Integer.MIN_VALUE && right == -1) {
            throw new ArithmeticException("integer overflow");
        }
        return left / right;
    }

    public static int intFloorQuotient(int left, int right) {
        if (right == 0) {
            throw new ArithmeticException("division by zero");
        }
        return Math.floorDiv(left, right);
    }

    public static int intFloorModulus(int left, int right) {
        if (right == 0) {
            throw new ArithmeticException("division by zero");
        }
        return Math.floorMod(left, right);
    }

    public static int intModulus(int left, int right) {
        if (right == 0) {
            throw new ArithmeticException("division by zero");
        }
        return left % right;
    }

    /** ints/Power: integral pow with overflow checked against long. */
    public static int intPower(int base, int exponent) {
        if (exponent < 0) {
            throw new ArithmeticException("negative exponent");
        }
        long result = 1L;
        long b = base;
        int e = exponent;
        while (e > 0) {
            if ((e & 1) == 1) {
                result *= b;
            }
            b *= b;
            e >>= 1;
        }
        return checkedInt(result);
    }

    public static int intMinimum(List<Integer> inputs) {
        int best = Integer.MAX_VALUE;
        for (int v : inputs) {
            best = Math.min(best, v);
        }
        return inputs.isEmpty() ? 0 : best;
    }

    public static int intMaximum(List<Integer> inputs) {
        int best = Integer.MIN_VALUE;
        for (int v : inputs) {
            best = Math.max(best, v);
        }
        return inputs.isEmpty() ? 0 : best;
    }

    /** ints/Average: sum divided by count, empty set yields 0. */
    public static int intAverage(List<Integer> inputs) {
        return inputs.isEmpty() ? 0 : intSum(inputs) / inputs.size();
    }

    /** ints/FromFloat: truncate toward zero with the integer bounds applied. */
    public static int fromFloat(float value) {
        return checkedInt((long) value);
    }

    private static int checkedInt(long value) {
        if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
            throw new ArithmeticException("integer overflow");
        }
        return (int) value;
    }

    /** Caller-side fallbacks: overflow swallowed to 0, NaN swallowed to 0.0. */
    public static int intFallback() {
        return 0;
    }

    public static float floatFallback(float value) {
        return Float.isNaN(value) ? 0.0F : value;
    }

    /** floats/Power: 0^0 is NaN, not an exception (then swallowed to 0.0). */
    public static float floatPower(float base, float exponent) {
        if (base == 0.0F && exponent == 0.0F) {
            return Float.NaN;
        }
        return (float) Math.pow(base, exponent);
    }

    public static float floatSum(List<Float> inputs) {
        float total = 0.0F;
        for (float v : inputs) {
            total += v;
        }
        return total;
    }

    public static float floatProduct(List<Float> inputs) {
        float total = 1.0F;
        for (float v : inputs) {
            total *= v;
        }
        return total;
    }

    public static float floatMinimum(List<Float> inputs) {
        float best = Float.MAX_VALUE;
        for (float v : inputs) {
            best = Math.min(best, v);
        }
        return inputs.isEmpty() ? 0.0F : best;
    }

    public static float floatMaximum(List<Float> inputs) {
        float best = -Float.MAX_VALUE;
        for (float v : inputs) {
            best = Math.max(best, v);
        }
        return inputs.isEmpty() ? 0.0F : best;
    }

    public static float floatAverage(List<Float> inputs) {
        return inputs.isEmpty() ? 0.0F : floatSum(inputs) / inputs.size();
    }

    public static float floatFloor(float value) {
        return (float) Math.floor(value);
    }

    public static float floatCeiling(float value) {
        return (float) Math.ceil(value);
    }

    /** floats/Round: Math.round then widen back to float. */
    public static float floatRound(float value) {
        return Math.round(value);
    }

    public static float floatTruncate(float value) {
        return (float) (int) value;
    }

    public static float floatSine(float value) {
        return (float) Math.sin(value);
    }

    public static float floatCosine(float value) {
        return (float) Math.cos(value);
    }

    public static float floatSquareRoot(float value) {
        return (float) Math.sqrt(value);
    }

    public static float floatAbsolute(float value) {
        return Math.abs(value);
    }

    public static float floatNegate(float value) {
        return -value;
    }

    /** floats/FromInt: exact widening. */
    public static float fromInt(int value) {
        return value;
    }

    /** DispatcherProvider: first case whose condition passes wins. */
    public static <T> T selectFirst(List<T> cases, List<Boolean> conditions, T fallback) {
        for (int i = 0; i < cases.size(); i++) {
            if (i < conditions.size() && conditions.get(i)) {
                return cases.get(i);
            }
        }
        return fallback;
    }

    /** ConditionalProvider: the false branch defaults to exactly 0 / 0.0. */
    public static int conditionalInt(boolean condition, int onTrue, int onFalse) {
        return condition ? onTrue : onFalse;
    }

    public static float conditionalFloat(boolean condition, float onTrue, float onFalse) {
        return condition ? onTrue : onFalse;
    }

    /** AggregateProvider: an empty inputs set is rejected at load time. */
    public static boolean aggregateValid(int inputCount) {
        return inputCount >= 1;
    }

    /** RangeProvider: no min <= max check at load time. */
    public static boolean rangeValid() {
        return true;
    }
}

package vanillabackfill;

/**
 * ExperimentalRedstoneWireEvaluator.txt: two-phase redstone wire evaluation.
 *
 * Phase one collects the largest received signal over the shape, phase two
 * spreads it to the neighbours with one step of decay. The 1.21.1 default
 * evaluator is untouched; this is a separate evaluator the mod can opt into.
 */
public final class RedstoneEvaluator {

    public static final int MAX_SIGNAL = 15;
    public static final int DECAY_PER_BLOCK = 1;

    private RedstoneEvaluator() {}

    /** Phase 1: largest incoming signal at this position. */
    public static int collect(int[] incomingSignals) {
        int best = 0;
        for (int signal : incomingSignals) {
            best = Math.max(best, Math.min(signal, MAX_SIGNAL));
        }
        return best;
    }

    /** Phase 2: signal offered to one neighbour. */
    public static int spread(int collected) {
        return Math.max(0, Math.min(collected, MAX_SIGNAL) - DECAY_PER_BLOCK);
    }

    /** Two-phase result for a wire position. */
    public static int evaluate(int[] incomingSignals) {
        return spread(collect(incomingSignals));
    }
}

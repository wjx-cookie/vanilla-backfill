package vanillabackfill;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * /stopwatch server state, from StopwatchCommand.txt.
 *
 * A stopwatch is real elapsed time measured on the server, not game ticks.
 * Creation refuses a name that already exists, restart and remove refuse a
 * name that does not exist, and query returns floor(elapsed * scale) so the
 * value can feed /execute store.
 */
public final class StopwatchService {

    private static final Map<String, Long> STARTED_NANOS = new LinkedHashMap<>();

    private StopwatchService() {}

    /** Called once from the support layer installer; no vanilla state touched. */
    public static void bindToCommands() {}

    public static boolean create(String id) {
        synchronized (STARTED_NANOS) {
            if (STARTED_NANOS.containsKey(id)) {
                return false;
            }
            STARTED_NANOS.put(id, System.nanoTime());
            return true;
        }
    }

    /** Negative means the name is absent. */
    public static double elapsedSeconds(String id) {
        synchronized (STARTED_NANOS) {
            Long started = STARTED_NANOS.get(id);
            return started == null ? -1.0D : (System.nanoTime() - started) / 1_000_000_000.0D;
        }
    }

    public static boolean restart(String id) {
        synchronized (STARTED_NANOS) {
            return STARTED_NANOS.replace(id, System.nanoTime()) != null;
        }
    }

    public static boolean remove(String id) {
        synchronized (STARTED_NANOS) {
            return STARTED_NANOS.remove(id) != null;
        }
    }

    public static Set<String> ids() {
        synchronized (STARTED_NANOS) {
            return Set.copyOf(STARTED_NANOS.keySet());
        }
    }

    /** Command result value: floor(elapsed seconds * scale). */
    public static int scaledResult(String id, double scale) {
        double elapsed = elapsedSeconds(id);
        return elapsed < 0.0D ? 0 : (int) Math.floor(elapsed * scale);
    }
}

package vanillabackfill;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Server-side waypoint state, from server/waypoints/ServerWaypointManager.txt
 * and WaypointCommand.txt. This is the data half of the LocatorBar unit: the
 * server owns emitters and refreshes connections; the client only draws.
 */
public final class WaypointService {

    public record Icon(Integer color, String style) {}

    public static final class Emitter {
        private Integer color;
        private String style;

        public Integer color() {
            return color;
        }

        public String style() {
            return style;
        }

        public void setColor(Integer value) {
            color = value;
        }

        public void setStyle(String value) {
            style = value;
        }
    }

    private static final Map<String, Emitter> EMITTERS = new LinkedHashMap<>();

    private WaypointService() {}

    public static void install() {}

    public static void addEmitter(String id) {
        EMITTERS.putIfAbsent(id, new Emitter());
    }

    public static void removeEmitter(String id) {
        EMITTERS.remove(id);
    }

    public static Emitter emitter(String id) {
        return EMITTERS.get(id);
    }

    public static Set<String> emitterIds() {
        return Set.copyOf(EMITTERS.keySet());
    }

    public static int emitterCount() {
        return EMITTERS.size();
    }

    /** Team colour converted to an RGB integer, alpha discarded. */
    public static int colorFromRgb(int rgb) {
        return rgb & 0xFFFFFF;
    }

    /** Hex colour: take six uppercase ARGB digits, drop the high alpha byte. */
    public static String colorText(int argb) {
        return String.format(Locale.ROOT, "%06X", argb & 0xFFFFFF);
    }

    /** setWaypointStyle / setWaypointColor / reset both return 0. */
    public static int modifyResult() {
        return 0;
    }

    /** Connection refresh is triggered by a manager update, not by the client. */
    public static boolean needsConnectionRefresh(String id) {
        return EMITTERS.containsKey(id);
    }
}

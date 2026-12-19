package vanillabackfill;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Server-side dialog state, from server/dialog/*.txt and DialogCommand.txt.
 *
 * A dialog is data owned by the server; the client only displays it. No
 * vanilla screen class is replaced, and the clear command only sends an
 * empty dialog down, leaving server state alone (the spec says so explicitly).
 */
public final class DialogService {

    /** DialogTypes.txt: 10 concrete dialog kinds. */
    public enum Kind {
        SIMPLE,
        NOTICE,
        CONFIRMATION,
        BUTTON_LIST,
        DIALOG_LIST,
        MULTI_ACTION,
        SERVER_LINKS
    }

    public record Dialog(String id, Kind kind, String title, int buttonCount, int inputCount) {}

    private static final Map<String, Dialog> REGISTRY = new LinkedHashMap<>();

    private DialogService() {}

    public static void install() {
        // No vanilla registry is touched; content registers its own dialogs here.
    }

    public static boolean register(String id, Kind kind, String title, int buttonCount, int inputCount) {
        if (id == null || kind == null || REGISTRY.containsKey(id)) {
            return false;
        }
        REGISTRY.put(id, new Dialog(id, kind, title, buttonCount, inputCount));
        return true;
    }

    public static Dialog get(String id) {
        return REGISTRY.get(id);
    }

    public static Set<String> ids() {
        return Set.copyOf(REGISTRY.keySet());
    }

    public static int count() {
        return REGISTRY.size();
    }

    /** showDialog: one tracker entry per target player. */
    public static int showTargets(Set<String> targetIds) {
        return targetIds == null ? 0 : targetIds.size();
    }

    /** clearDialog: an empty interface packet per target, no state change. */
    public static int clearTargets(Set<String> targetIds) {
        return targetIds == null ? 0 : targetIds.size();
    }

    /** Response text: single target uses the player name, many uses the count. */
    public static String responseKey(String base, int targetCount) {
        return "commands.dialog." + base + (targetCount == 1 ? ".single" : ".multiple");
    }
}

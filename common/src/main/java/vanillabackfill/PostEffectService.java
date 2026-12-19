package vanillabackfill;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * PostEffectCommand.txt: a per-player post-effect stack on the server.
 * 1.21.1 has no CommandResponseTracker and no post-effect stack on the
 * player, so results are tracked here instead of replacing vanilla feedback.
 */
public final class PostEffectService {

    private static final Map<String, LinkedHashSet<String>> STACKS = new LinkedHashMap<>();

    private PostEffectService() {}

    private static LinkedHashSet<String> stack(String playerName) {
        return STACKS.computeIfAbsent(playerName, k -> new LinkedHashSet<>());
    }

    public static boolean add(String playerName, String effectId) {
        return stack(playerName).add(effectId);
    }

    public static int clear(String playerName) {
        int size = stack(playerName).size();
        stack(playerName).clear();
        return size;
    }

    public static boolean remove(String playerName, String effectId) {
        return stack(playerName).remove(effectId);
    }

    public static List<String> list(String playerName) {
        return new ArrayList<>(stack(playerName));
    }

    public static int count(String playerName) {
        return stack(playerName).size();
    }

    /** Empty text uses the empty key; otherwise id list joined with ", ". */
    public static String joined(String playerName) {
        return String.join(", ", list(playerName));
    }

    /** Success count for the command response tracker. */
    public static int successCount(Set<String> targetNames, String effectId, boolean add) {
        int n = 0;
        for (String name : targetNames) {
            if (add ? add(name, effectId) : remove(name, effectId)) {
                n++;
            }
        }
        return n;
    }
}

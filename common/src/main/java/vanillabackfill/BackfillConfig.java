package vanillabackfill;

import java.util.Locale;

/**
 * Runtime switches. Defaults are the least invasive values; nothing here
 * patches a vanilla class. Guarded mixins are only consulted when a guard
 * says the object belongs to this mod.
 */
public final class BackfillConfig {

    private static final String PREFIX = "backfill.";

    private BackfillConfig() {}

    public static boolean enabled() {
        return bool("enabled", true);
    }

    public static boolean mixinsEnabled() {
        return enabled() && bool("mixins", true);
    }

    public static boolean clientVisualsEnabled() {
        return bool("clientVisuals", true);
    }

    public static boolean bool(String key, boolean fallback) {
        String value = System.getProperty(PREFIX + key);
        if (value == null) {
            value = System.getenv("BACKFILL_" + key.toUpperCase(Locale.ROOT).replace('.', '_'));
        }
        return value == null ? fallback : Boolean.parseBoolean(value.trim());
    }

    public static int integer(String key, int fallback) {
        String value = System.getProperty(PREFIX + key);
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}

package vanillabackfill.content.system;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Middle-layer pack-format negotiation, RUNTIME form.
 *
 *  26.4 pack.mcmeta uses "min_format"/"max_format" (an array [104, 0] or
 *  an object); 1.21.1's PackMetadataSection.CODEC requires a single int
 *  "pack_format" and rejects the pack before it can be selected. This class
 *  implements the exact same rule as the verify_backfill.py middle-layer
 *  fixture (104.0 -> 104, legacy int untouched, malformed rejected), so the
 *  negotiation is available to product code rather than only to a test.
 *
 *  The load-time insertion point (a mixin before Pack.readPackMetadata
 *  parses the codec) is still an explicit gap in docs/known_diffs.md; this
 *  class is the rule that insertion point consumes. */
public final class MiddleLayerPackMetadata {
    private MiddleLayerPackMetadata() {}

    /** Returns the 1.21.1 pack_format int for a 26.4/legacy pack.mcmeta,
     *  or -1 when the metadata is malformed and must be rejected. */
    public static int toPackFormat(JsonObject meta) {
        if (meta == null) return -1;
        if (meta.has("pack_format")) {
            JsonElement legacy = meta.get("pack_format");
            if (!legacy.isJsonPrimitive() || !legacy.getAsJsonPrimitive().isNumber()) return -1;
            return legacy.getAsInt();
        }
        JsonElement max = meta.get("max_format");
        if (max == null) max = meta.get("min_format");
        if (max == null) return -1;
        int major = major(max);
        if (major < 0) return -1;
        return major;
    }

    private static int major(JsonElement e) {
        if (e.isJsonArray()) {
            if (e.getAsJsonArray().size() == 0) return -1;
            JsonElement first = e.getAsJsonArray().get(0);
            return first.isJsonPrimitive() && first.getAsJsonPrimitive().isNumber()
                    ? first.getAsInt() : -1;
        }
        if (e.isJsonObject()) {
            JsonElement m = e.getAsJsonObject().get("major");
            return m != null && m.isJsonPrimitive() && m.getAsJsonPrimitive().isNumber()
                    ? m.getAsInt() : -1;
        }
        return e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()
                ? e.getAsInt() : -1;
    }

    public static int toPackFormat(String json) {
        try {
            JsonElement e = JsonParser.parseString(json);
            return e.isJsonObject() ? toPackFormat(e.getAsJsonObject()) : -1;
        } catch (RuntimeException ex) {
            return -1;
        }
    }
}

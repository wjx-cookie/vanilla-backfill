package vanillabackfill;

import java.util.ArrayList;
import java.util.List;

/**
 * Conflicts that must be resolved by choice, not by code. A 1.21.1 A is never
 * deleted to make room for a 26.4 B; the entry is recorded here and will be
 * written into the README at the documentation stage.
 *
 * OverlapPolicy owns the "A and C implement the same B" cases and forwards its
 * CONFLICT rows through overlapConflicts(). This class keeps only the cases
 * where 1.21.1 has no carrier for the behaviour at all, so no conflict is
 * recorded twice.
 */
public final class ConflictNotes {

    public record Note(String unit, String vanillaA, String backfillB, String resolution) {}

    private static final List<Note> NOTES = List.of(
            new Note("version",
                    "1.21.1 只有 DetectedVersion/WorldVersion 数据类，无 /version 命令",
                    "26.4 /version 输出 data/protocol/pack 版本",
                    "命令输出注明是模组报告值，不是引擎真实版本，README 标注")
    );

    private ConflictNotes() {}

    public static List<Note> notes() {
        return NOTES;
    }

    /** Single external出口 for README: local notes plus overlap-policy conflicts. */
    public static List<String> allConflictDescriptions() {
        List<String> out = new ArrayList<>();
        for (Note note : NOTES) {
            out.add(note.unit() + ": " + note.resolution());
        }
        for (String behaviour : OverlapPolicy.conflictBehaviours()) {
            OverlapPolicy.Overlap overlap = OverlapPolicy.get(behaviour);
            out.add(behaviour + ": " + overlap.landingNote());
        }
        return out;
    }

    public static int count() {
        return allConflictDescriptions().size();
    }
}

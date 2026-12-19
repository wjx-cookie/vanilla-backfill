package vanillabackfill;

/** Identity of the single reference snapshot this tree is built against. */
public record BackfillSpec(String version, String sourceBranch, String sourceHash) {
    public static BackfillSpec empty() {
        return new BackfillSpec("26.4", "mc/26.4", "");
    }
}

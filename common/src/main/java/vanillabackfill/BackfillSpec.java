package vanillabackfill;

/**
 * Identity of the single reference snapshot this tree is built against.
 * sourceHash is the jar_sha1 from status/26.4.json in the reference repository,
 * i.e. the sha1 of the jar that produced the decompiled 26.4 sources. It
 * identifies the snapshot only; pseudocode blocks do not carry per-method
 * hashes.
 */
public record BackfillSpec(String version, String sourceBranch, String sourceHash) {
    public static final String SOURCE_JAR_SHA1 = "4c2bf9e253762186ec9d85a4583ace96caa2a82e";

    public static BackfillSpec empty() {
        return new BackfillSpec("26.4", "mc/26.4", SOURCE_JAR_SHA1);
    }
}

package vanillabackfill.compat;

/** Version API differences are wrapped here, never scattered through content code. */
public final class VanillaCompat {
    private VanillaCompat() {}

    /** Wrap changed vanilla calls here; keep //? conditionals inside this package. */
    public static String resourceId(String namespace, String path) {
        return namespace + ":" + path;
    }
}

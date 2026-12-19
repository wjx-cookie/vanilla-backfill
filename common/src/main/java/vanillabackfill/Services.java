package vanillabackfill;

import java.util.ServiceLoader;

/** Resolves the loader adapter without naming any loader-specific class. */
public final class Services {

    private static PlatformBridge bridge;

    private Services() {}

    public static PlatformBridge bridge() {
        PlatformBridge current = bridge;
        if (current == null) {
            current = ServiceLoader.load(PlatformBridge.class, PlatformBridge.class.getClassLoader())
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("No PlatformBridge service registered"));
            bridge = current;
        }
        return current;
    }
}

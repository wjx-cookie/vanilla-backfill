package vanillabackfill.platform;

import java.util.ServiceLoader;

/** Stable interface behind which all loader differences are hidden. */
public interface PlatformHelper {
    String loaderId();

    static PlatformHelper get() {
        return ServiceLoader.load(PlatformHelper.class)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("no platform helper registered"));
    }
}

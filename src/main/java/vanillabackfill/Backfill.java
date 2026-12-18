package vanillabackfill;

import vanillabackfill.platform.PlatformHelper;

/**
 * Shared entry point. Contains no loader-specific API so the same class is
 * valid on both Fabric and NeoForge; loader differences live behind
 * {@link PlatformHelper} and are supplied by ServiceLoader.
 */
public final class Backfill {
    public static final String MOD_ID = "backfill";
    private static final System.Logger LOG = System.getLogger("vanilla-backfill");

    private Backfill() {}

    public static void onInitialize() {
        String loader;
        try {
            loader = PlatformHelper.get().loaderId();
        } catch (IllegalStateException e) {
            LOG.log(System.Logger.Level.WARNING, "No platform helper registered", e);
            loader = "unknown";
        }
        LOG.log(System.Logger.Level.INFO,
                "vanilla-backfill 1.21.1-26.4.0 initializing on " + loader
                        + " with " + ConfigOptions.OPTIONS.size() + " toggleable units");
    }
}

package vanillabackfill;

/**
 * Shared initialisation. Both loader entrypoints call exactly this method;
 * all game logic lives in the common sourceset, so a dedicated server needs
 * no client class to start the backport.
 */
public final class BackfillBootstrap {

    private static boolean started;

    private BackfillBootstrap() {}

    public static synchronized void init() {
        if (started) {
            return;
        }
        started = true;
        RegistrationPlan plan = RegistrationPlan.current();
        BackfillGuards.installIds(plan.idSet());
        ContentLayers.install();
        Services.bridge().register(plan);
    }

    /** Loader lifecycle hooks call this on a dedicated or integrated server. */
    public static void onServerStarting() {
        if (!BackfillConfig.enabled()) {
            return;
        }
        SupportLayers.install();
    }
}
